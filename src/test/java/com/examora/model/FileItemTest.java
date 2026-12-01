package com.examora.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileItemTest {

    @Test
    void iconMengikutiMimeTypeDanFileType() {
        FileItem pdf = new FileItem();
        pdf.setMimeType("application/pdf");
        assertEquals("bi-file-earmark-pdf", pdf.getFileIconClass());

        FileItem image = new FileItem();
        image.setFileType("image");
        assertEquals("bi-file-earmark-image", image.getFileIconClass());

        FileItem word = new FileItem();
        word.setMimeType("application/msword");
        assertEquals("bi-file-earmark-word", word.getFileIconClass());

        FileItem unknown = new FileItem();
        unknown.setFileType("lain");
        assertEquals("bi-file-earmark", unknown.getFileIconClass());
    }

    @Test
    void aksesorDefaultAmanUntukJsp() {
        FileItem file = new FileItem();
        assertEquals(0, file.getDownloadCount());
        assertEquals(false, file.getIsPublic());
        assertEquals("bi-file-earmark", file.getFileIconClass());
    }
}