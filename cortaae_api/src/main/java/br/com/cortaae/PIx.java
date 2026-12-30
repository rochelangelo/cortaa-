package br.com.cortaae;

import java.math.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

public final class PIx {
    public static String copiaECola(String chave, String nome, String cidade, BigDecimal valor) {
        String urlPix = campo("00", "01")
                    + campo("26", campo("00", "br.gov.bcb.pix") + campo("01", chave))
                    + campo("52", "0000") + campo("53", "986")
                    + campo("54", valor.setScale(2, RoundingMode.HALF_UP).toPlainString())
                    + campo("58", "BR") + campo("59", limpar(nome, 25))
                    + campo("60", limpar(cidade, 15))
                    + campo("62", campo("05", "***")) + "6304";

        return urlPix + crc16(urlPix);
    }

    private static String campo(String id, String valor) {
        return id + String.format("%02d", valor.length()) + valor;
    }

    private static String limpar(String texto, int max) {
        String textoLimpo = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("[^A-Za-z0-9 ]", "").trim();

        return textoLimpo.length() > max ? textoLimpo.substring(0, max) : textoLimpo;
    }

    private static String crc16(String texto) {
        int crc = 0xFFFF;
        for (byte b : texto.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) {
                crc = ((crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1) & 0xFFFF;
            }
        }

        return String.format("%04X" , crc);
    }
}
