/*-
 * ========================LICENSE_START=================================
 * NavExt Runtime
 * %%
 * Copyright (C) 2019 - 2023 4Soft GmbH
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
package com.foursoft.harness.navext.runtime.io.validation;

import com.foursoft.harness.navext.runtime.io.TestData;
import com.foursoft.harness.navext.runtime.io.utils.XMLIOException;
import com.foursoft.harness.navext.runtime.io.validation.LogValidator.ErrorLocation;
import com.foursoft.harness.navext.runtime.io.write.XMLWriter;
import com.foursoft.harness.navext.runtime.io.write.xmlmeta.XMLMeta;
import com.foursoft.harness.navext.runtime.io.write.xmlmeta.comments.Comments;
import com.foursoft.harness.navext.runtime.model.Root;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.xml.validation.Schema;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;

import static org.assertj.core.api.Assertions.*;

class XMLValidationTest {

    public static XMLValidation getXmlValidation() {
        final Schema schema = TestData.getBasicSchema();
        return new XMLValidation(schema);
    }

    @Test
    void validateXML() throws IOException {
        final XMLValidation xmlValidation = getXmlValidation();

        final String content = new String(
                Files.readAllBytes(TestData.getPath(TestData.VALIDATE_BASIC_TEST_XML)));

        final Collection<ErrorLocation> errors = xmlValidation.validateXML(content);
        assertThat(errors)
                .isEmpty();

        final Collection<ErrorLocation> errors2 = xmlValidation.validateXML(content, StandardCharsets.UTF_8);
        assertThat(errors2)
                .containsExactlyElementsOf(errors);
    }

    @Test
    void validateDuplicateXmlElementError() throws IOException {
        final XMLValidation xmlValidation = getXmlValidation();

        final String content = new String(
                Files.readAllBytes(TestData.getPath(TestData.VALIDATE_DUPLICATE_ELEMENT_TEST_XML)));

        final Collection<ErrorLocation> errors = xmlValidation.validateXML(content);
        assertThat(errors)
                .isNotEmpty()
                .hasSize(2)
                .allSatisfy(el -> assertThat(el)
                        .returns(21, x -> x.line)
                        .returns(true, x -> x.message.contains("id_8")));

        final Collection<ErrorLocation> errors2 = xmlValidation.validateXML(content, StandardCharsets.UTF_8);
        assertThat(errors2)
                .containsExactlyElementsOf(errors);
    }

    @Test
    void validateDoubleHyphenInXmlCommentError() throws IOException {
        // Validate that no error is thrown when writing an Object with a double hyphen in an XML comment.
        final Root root = TestData.readBasicXml();
        final XMLWriter<Root> xmlWriter = new XMLWriter<>(Root.class);

        final XMLMeta xmlMeta = new XMLMeta();
        final Comments comments = new Comments();
        comments.put(root, "Hello -- World");
        xmlMeta.setComments(comments);
        final String result = xmlWriter.writeToString(root, xmlMeta);
        assertThat(result).contains("Hello - - World");

        final XMLValidation xmlValidation = getXmlValidation();
        assertThatNoException()
                .isThrownBy(() -> xmlValidation.validateXML(result));
        assertThatNoException()
                .isThrownBy(() -> xmlValidation.validateXML(result, StandardCharsets.UTF_8));

        // Validate that an error is thrown when validating an XML string with a double hyphen in an XML comment.
        final String content = new String(
                Files.readAllBytes(TestData.getPath(TestData.VALIDATE_DOUBLE_HYPHEN_TEST_XML)));

        assertThatExceptionOfType(XMLIOException.class)
                .isThrownBy(() -> xmlValidation.validateXML(content))
                .withCauseInstanceOf(XMLIOException.class)
                .havingCause()
                .withMessageContaining("--");

        assertThatExceptionOfType(XMLIOException.class)
                .isThrownBy(() -> xmlValidation.validateXML(content, StandardCharsets.UTF_8))
                .withCauseInstanceOf(XMLIOException.class)
                .havingCause()
                .withMessageContaining("--");
    }

    @Test
    void testValidateXMLValid() {
        // Only testing the method taking a Path since it calls the method taking an XML String.
        final Path validXmlPath = TestData.getPath(TestData.VALIDATE_BASIC_TEST_XML);

        final Schema schema = TestData.getBasicSchema();
        final Collection<String> errors = new ArrayList<>();

        Assertions.assertThatNoException()
                .isThrownBy(() -> XMLValidation.validateXML(schema, validXmlPath, null));
        Assertions.assertThatNoException()
                .isThrownBy(() -> XMLValidation.validateXML(schema, validXmlPath, errors::add));

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void testValidateXMLInvalid() {
        // Only testing the method taking a Path since it calls the method taking an XML String.
        final Path invalidXmlPath = TestData.getPath(TestData.VALIDATE_DUPLICATE_ELEMENT_TEST_XML);

        final Schema schema = TestData.getBasicSchema();
        final Collection<String> errors = new ArrayList<>();

        Assertions.assertThatExceptionOfType(XmlValidationException.class)
                .isThrownBy(() -> XMLValidation.validateXML(schema, invalidXmlPath, null));
        Assertions.assertThatExceptionOfType(XmlValidationException.class)
                .isThrownBy(() -> XMLValidation.validateXML(schema, invalidXmlPath, errors::add));

        assertThat(errors)
                .hasSize(1);  // IntelliJ bug, will not fail.
    }

    @Test
    void testValidateXMLWithFolder() {
        // Fails since it's not a file.
        final Path folderPath = TestData.getPath(TestData.VALIDATE_BASIC_TEST_XML).getParent();

        final Schema schema = TestData.getBasicSchema();
        final Collection<String> errors = new ArrayList<>();

        Assertions.assertThatExceptionOfType(XMLIOException.class)
                .isThrownBy(() -> XMLValidation.validateXML(schema, folderPath, null));
        Assertions.assertThatExceptionOfType(XMLIOException.class)
                .isThrownBy(() -> XMLValidation.validateXML(schema, folderPath, errors::add));

        assertThat(errors)
                .isEmpty();  // Fails before even running the validation.
    }

    private static String basicXmlWithEncoding(final String encoding) throws IOException {
        final String content = Files.readString(TestData.getPath(TestData.VALIDATE_BASIC_TEST_XML));
        return content.replace("<?xml version=\"1.0\" ?>", "<?xml version=\"1.0\" encoding=\"" + encoding + "\"?>")
                .replace("some value</anotherAttribute>", "gr\u00fc\u00dfe</anotherAttribute>");
    }

    @Test
    void validateXMLStringUsesDeclaredEncoding() throws IOException {
        final String content = basicXmlWithEncoding("UTF-16");

        assertThat(getXmlValidation().validateXML(content))
                .isEmpty();
    }

    @Test
    void validateXMLStringWithoutDeclaredEncodingUsesUtf8() throws IOException {
        final String content = basicXmlWithEncoding("UTF-8").replace(" encoding=\"UTF-8\"", "");

        assertThat(getXmlValidation().validateXML(content))
                .isEmpty();
    }

    @Test
    void validateXMLStringWithUnknownEncodingReportsError() throws IOException {
        final String content = basicXmlWithEncoding("no-such-encoding");

        assertThatExceptionOfType(XMLIOException.class)
                .isThrownBy(() -> getXmlValidation().validateXML(content));
    }

    @Test
    void validateXMLFileUsesDeclaredEncoding(@TempDir final Path tempDir) throws IOException {
        final Schema schema = TestData.getBasicSchema();

        for (final String encoding : new String[]{"ISO-8859-1", "windows-1252", "UTF-16", "UTF-8"}) {
            final Path file = tempDir.resolve("test-" + encoding + ".xml");
            Files.write(file, basicXmlWithEncoding(encoding).getBytes(Charset.forName(encoding)));

            assertThatNoException()
                    .as(encoding)
                    .isThrownBy(() -> XMLValidation.validateXML(schema, file, null));
        }
    }

    @Test
    void validateXMLFileStillReportsSchemaViolationsForNonUtf8File(@TempDir final Path tempDir) throws IOException {
        final Schema schema = TestData.getBasicSchema();
        final Path file = tempDir.resolve("invalid.xml");
        final String invalid = basicXmlWithEncoding("ISO-8859-1").replace("<xyz>value</xyz>", "<abc>value</abc>");
        Files.write(file, invalid.getBytes(StandardCharsets.ISO_8859_1));

        assertThatExceptionOfType(XmlValidationException.class)
                .isThrownBy(() -> XMLValidation.validateXML(schema, file, null));
    }

}
