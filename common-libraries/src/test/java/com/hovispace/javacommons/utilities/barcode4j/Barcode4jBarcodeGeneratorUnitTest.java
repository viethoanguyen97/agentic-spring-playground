package com.hovispace.javacommons.utilities.barcode4j;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Reads every generated image back with the ZXing decoder. */
public class Barcode4jBarcodeGeneratorUnitTest {

    @Test
    public void test_that_upc_a_can_be_decoded() throws Exception {
        assertDecodesTo(
                Barcode4jBarcodeGenerator.generateUPCABarcodeImage("012345678905"),
                BarcodeFormat.UPC_A,
                "012345678905");
    }

    @Test
    public void test_that_ean_13_can_be_decoded() throws Exception {
        assertDecodesTo(
                Barcode4jBarcodeGenerator.generateEAN13BarcodeImage("4006381333931"),
                BarcodeFormat.EAN_13,
                "4006381333931");
    }

    @Test
    public void test_that_code_128_can_be_decoded() throws Exception {
        assertDecodesTo(
                Barcode4jBarcodeGenerator.generateCode128BarcodeImage("Hello-128"),
                BarcodeFormat.CODE_128,
                "Hello-128");
    }

    @Test
    public void test_that_pdf_417_can_be_decoded() throws Exception {
        assertDecodesTo(
                Barcode4jBarcodeGenerator.generatePDF417BarcodeImage("Hello PDF417"),
                BarcodeFormat.PDF_417,
                "Hello PDF417");
    }

    @Test
    public void test_that_long_pdf_417_can_be_decoded() throws Exception {
        String text = "Hello PDF417 text. ".repeat(20);
        assertDecodesTo(Barcode4jBarcodeGenerator.generatePDF417BarcodeImage(text), BarcodeFormat.PDF_417, text);
    }

    @Test
    public void test_that_wrong_check_digit_is_rejected() {
        assertThatThrownBy(() -> Barcode4jBarcodeGenerator.generateEAN13BarcodeImage("4006381333932"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static void assertDecodesTo(BufferedImage image, BarcodeFormat format, String text) throws Exception {
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Result result = new MultiFormatReader()
                .decode(
                        bitmap,
                        Map.of(DecodeHintType.POSSIBLE_FORMATS, List.of(format), DecodeHintType.TRY_HARDER, true));
        assertThat(result.getBarcodeFormat()).isEqualTo(format);
        assertThat(result.getText()).isEqualTo(text);
    }
}
