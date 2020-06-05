package dk.bpas.wfmarchive.service;

public interface PdfService {
    String NAME = "wfmarchive_PdfService";

    void Convert(String tiffFileName, String pdfFilename)
}