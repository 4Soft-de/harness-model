/*-
 * ========================LICENSE_START=================================
 * Compatibility Core
 * %%
 * Copyright (C) 2020 - 2026 4Soft GmbH
 * %%
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 * =========================LICENSE_END==================================
 */
package com.foursoft.harness.compatibility.core;

import com.foursoft.harness.compatibility.core.exception.WrapperException;
import com.foursoft.harness.compatibility.core.util.ClassUtils;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlIDREF;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Invocation handler of a contained copy, see {@link WrapperProxyFactory#createContainedCopy(Object, String)}.
 * <p>
 * The copy answers with its own xs:ID and hands out copies of what it contains, each with an id derived from
 * its own. Whether a property is contained or referenced is read from the JAXB annotations of the class the
 * copy is an instance of: a property annotated with {@link XmlIDREF} is referenced and stays the object of the
 * model. Everything else is delegated to the wrapper of the copied object. A value set on a contained
 * property is kept in the copy, so that the copied object is not changed.
 */
final class ContainedCopyHandler implements InvocationHandler {

    private static final String GET_PREFIX = "get";
    private static final String SET_PREFIX = "set";
    private static final String GET_XML_ID = "getXmlId";
    private static final String SET_XML_ID = "setXmlId";

    /**
     * Names of the contained properties of a class, lower case and without the accessor prefix.
     */
    private static final ClassValue<Set<String>> CONTAINED_PROPERTIES = new ClassValue<>() {
        @Override
        protected Set<String> computeValue(final Class<?> type) {
            final Set<String> properties = new LinkedHashSet<>();
            for (Class<?> current = type; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                for (final Field field : current.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())
                            && (field.isAnnotationPresent(XmlElement.class)
                            || field.isAnnotationPresent(XmlElements.class))
                            && !field.isAnnotationPresent(XmlIDREF.class)) {
                        properties.add(field.getName().toLowerCase(Locale.ROOT));
                    }
                }
            }
            return properties;
        }
    };

    private final WrapperProxyFactory factory;
    private final InvocationHandler delegate;
    private final Map<String, Object> containedValues = new HashMap<>();
    private String xmlId;
    private int unnamedCopies;

    ContainedCopyHandler(final WrapperProxyFactory factory, final InvocationHandler delegate, final String xmlId) {
        this.factory = factory;
        this.delegate = delegate;
        this.xmlId = xmlId;
    }

    @Override
    public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
        final String name = method.getName();
        final int parameterCount = method.getParameterCount();
        if (GET_XML_ID.equals(name) && parameterCount == 0) {
            return xmlId;
        }
        if (SET_XML_ID.equals(name) && parameterCount == 1) {
            xmlId = (String) args[0];
            return null;
        }
        if (parameterCount == 0 && isContained(proxy, name, GET_PREFIX)) {
            if (!containedValues.containsKey(name)) {
                containedValues.put(name, copyOf(delegate.invoke(proxy, method, args)));
            }
            return containedValues.get(name);
        }
        if (parameterCount == 1 && method.getReturnType() == void.class && isContained(proxy, name, SET_PREFIX)) {
            containedValues.put(GET_PREFIX + name.substring(SET_PREFIX.length()), args[0]);
            return null;
        }
        return delegate.invoke(proxy, method, args);
    }

    private boolean isContained(final Object proxy, final String methodName, final String prefix) {
        if (!methodName.startsWith(prefix) || methodName.length() == prefix.length()) {
            return false;
        }
        final String property = methodName.substring(prefix.length()).toLowerCase(Locale.ROOT);
        return CONTAINED_PROPERTIES.get(ClassUtils.getNonProxyClass(proxy.getClass())).contains(property);
    }

    private Object copyOf(final Object value) {
        // JAXB holds the contained elements of a property in a list.
        if (value instanceof final Collection<?> collection) {
            final Collection<Object> copies = new ArrayList<>();
            collection.forEach(element -> copies.add(copyOfElement(element)));
            return copies;
        }
        return copyOfElement(value);
    }

    private Object copyOfElement(final Object element) {
        final Object target = element == null ? null : factory.getTarget(element);
        if (target == null) {
            // No proxy: a value, or an object the wrapper of the copy has created for it alone.
            return element;
        }
        return factory.createContainedCopy(target, xmlId + "_" + xmlIdOf(element));
    }

    private String xmlIdOf(final Object element) {
        try {
            final Object id = element.getClass().getMethod(GET_XML_ID).invoke(element);
            if (id != null) {
                return id.toString();
            }
        } catch (final NoSuchMethodException e) {
            // An object without xs:ID; it is named by its position below.
        } catch (final IllegalAccessException | InvocationTargetException e) {
            throw new WrapperException("Cannot read the xs:ID of " + element.getClass().getName() + ".", e);
        }
        unnamedCopies++;
        return ClassUtils.getNonProxyClass(element.getClass()).getSimpleName() + "_" + unnamedCopies;
    }

}
