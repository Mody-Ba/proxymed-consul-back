package com.proxymed.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.Map;

/**
 * Image PNG (en Base64, pour une balise img du template) du QR code imprime sur les fiches.
 * Partagee par les PDF de la Fiche 1 et de la Fiche 2 : seul le texte encode differe
 * (GenerateurContenuQr, GenerateurContenuQrSuivi). Correction d'erreur M, marge d'un module :
 * le QR reste lisible sur une fiche scannee (cf. DetecteurQrPdf).
 */
public final class ImageQrCode {

    static final int TAILLE_PX = 300;

    private ImageQrCode() {
    }

    public static String enBase64(String contenu) {
        try {
            BitMatrix matrice = new QRCodeWriter().encode(
                    contenu, BarcodeFormat.QR_CODE, TAILLE_PX, TAILLE_PX,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 1));
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrice, "PNG", png);
            return Base64.getEncoder().encodeToString(png.toByteArray());
        } catch (WriterException e) {
            throw new IllegalStateException("Impossible de generer le QR code : " + contenu, e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
