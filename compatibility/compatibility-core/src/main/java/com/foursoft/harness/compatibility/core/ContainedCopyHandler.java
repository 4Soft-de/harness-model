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
 * model. Everything else is delegated to the wrapper of the copied object.
 * <p>
 * The copied object is never changed through the copy: a value set on a property of the model is kept in the
 * copy, whether the property is contained or referenced, and a referenced list is handed out as a list of the
 * copy, so that adding to it leaves the list of the copied object as it is.
 */
final class ContainedCopyHandler implements InvocationHandler {

    private static final String GET_PREFIX = "get";
    private static final String IS_PREFIX = "is";
    private static final String SET_PREFIX = "set";
    private static final String GET_XML_ID = "getXmlId";
    private static final String SET_XML_ID = "setXmlId";

    /**
     * Whether a property of the model is contained or referenced.
     */
    private enum Kind {
        CONTAINED,
        REFERENCED
    }

    /**
     * The properties of the model of a class, by their name in lower case and without the accessor prefix.
     */
    private static final ClassValue<Map<String, Kind>> PROPERTIES = new ClassValue<>() {
        @Override
        protected Map<String, Kind> computeValue(final Class<?> type) {
            final Map<String, Kind> properties = new HashMap<>();
            for (Class<?> current = type; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                for (final Field field : current.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    final String property = field.getName().toLowerCase(Locale.ROOT);
                    if (field.isAnnotationPresent(XmlIDREF.class)) {
                        properties.put(property, Kind.REFERENCED);
                    } else if (field.isAnnotationPresent(XmlElement.class)
                            || field.isAnnotationPresent(XmlElements.class)) {
                        properties.put(property, Kind.CONTAINED);
                    }
                }
            }
            return properties;
        }
    };

    private final WrapperProxyFactory factory;
    private final InvocationHandler delegate;
    /**
     * Values of the copy, by the name of their property as in {@link #PROPERTIES}.
     */
    private final Map<String, Object> values = new HashMap<>();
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
        if (parameterCount == 0) {
            final String property = propertyOf(name, GET_PREFIX, IS_PREFIX);
            final Kind kind = kindOf(proxy, property);
            if (kind != null) {
                if (!values.containsKey(property)) {
                    values.put(property, valueOfCopy(kind, delegate.invoke(proxy, method, args)));
                }
                return values.get(property);
            }
        } else if (parameterCount == 1 && method.getReturnType() == void.class) {
            final String property = propertyOf(name, SET_PREFIX);
            if (kindOf(proxy, property) != null) {
                values.put(property, args[0]);
                return null;
            }
        }
        return delegate.invoke(proxy, method, args);
    }

    /**
     * @return The property the accessor of the given name accesses, in lower case, or {@code null} if the name
     * starts with none of the given prefixes.
     */
    private String propertyOf(final String methodName, final String... prefixes) {
        for (final String prefix : prefixes) {
            if (methodName.startsWith(prefix) && methodName.length() > prefix.length()) {
                return methodName.substring(prefix.length()).toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }

    private Kind kindOf(final Object proxy, final String property) {
        return property == null
                ? null
                : PROPERTIES.get(ClassUtils.getNonProxyClass(proxy.getClass())).get(property);
    }

    private Object valueOfCopy(final Kind kind, final Object value) {
        if (kind == Kind.CONTAINED) {
            return copyOf(value);
        }
        // A referenced object stays the object of the model; only the list holding it belongs to the copy.
        if (value instanceof final Set<?> set) {
            return new LinkedHashSet<Object>(set);
        }
        if (value instanceof final Collection<?> collection) {
            return new ArrayList<Object>(collection);
        }
        return value;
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
