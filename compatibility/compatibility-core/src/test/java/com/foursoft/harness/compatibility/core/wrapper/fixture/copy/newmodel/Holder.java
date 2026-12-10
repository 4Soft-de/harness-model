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
package com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlID;
import jakarta.xml.bind.annotation.XmlIDREF;

import java.util.ArrayList;
import java.util.List;

/**
 * Target version of an object that contains other objects and references one, annotated like a JAXB model.
 */
public class Holder {

    @XmlAttribute(name = "id")
    @XmlID
    protected String xmlId;
    @XmlElement(name = "Name")
    protected String name;
    @XmlElement(name = "Part")
    protected Part part;
    @XmlElement(name = "Parts")
    protected List<Part> parts;
    @XmlElement(name = "Reference")
    @XmlIDREF
    protected Part reference;
    @XmlElement(name = "Unnamed")
    protected Unnamed unnamed;
    @XmlElement(name = "Active")
    protected Boolean active;
    @XmlElement(name = "References")
    @XmlIDREF
    protected List<Part> references;

    public String getXmlId() {
        return xmlId;
    }

    public void setXmlId(final String xmlId) {
        this.xmlId = xmlId;
    }

    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public Part getPart() {
        return part;
    }

    public void setPart(final Part part) {
        this.part = part;
    }

    public List<Part> getParts() {
        if (parts == null) {
            parts = new ArrayList<>();
        }
        return parts;
    }

    public Part getReference() {
        return reference;
    }

    public void setReference(final Part reference) {
        this.reference = reference;
    }

    public Unnamed getUnnamed() {
        return unnamed;
    }

    public void setUnnamed(final Unnamed unnamed) {
        this.unnamed = unnamed;
    }

    public Boolean isActive() {
        return active;
    }

    public void setActive(final Boolean active) {
        this.active = active;
    }

    public List<Part> getReferences() {
        if (references == null) {
            references = new ArrayList<>();
        }
        return references;
    }

}
