package dk.bpas.wfmarchive.service;

import org.springframework.stereotype.Service;

import com.itextpdf.text.BadElementException
import com.itextpdf.text.Document
import com.itextpdf.text.DocumentException
import com.itextpdf.text.Image
import com.itextpdf.text.PageSize
import com.itextpdf.text.io.FileChannelRandomAccessSource
import com.itextpdf.text.pdf.PdfWriter
import com.itextpdf.text.pdf.RandomAccessFileOrArray
import com.itextpdf.text.pdf.codec.TiffImage

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

@Service(PdfService.NAME)
public class PdfServiceBean implements PdfService {

     void Convert(String tiffFileName, String pdfFilename) {

        try {
            Document pdf = new Document(PageSize.A4, 5, 5, 5, 5);

            PdfWriter.getInstance(pdf, new FileOutputStream(pdfFilename));
            pdf.open();

            int filesAdded = 0;
            try {
                FileChannelRandomAccessSource source = new FileChannelRandomAccessSource(
                        new FileInputStream(tiffFileName).getChannel());
                RandomAccessFileOrArray file = new RandomAccessFileOrArray(source);
                int pages = TiffImage.getNumberOfPages(file);
                for (int page = 1; page <= pages; page++) {
                    Image img = TiffImage.getTiffImage(file, page);
                    int indentation = 0
                    float scaler = ((pdf.getPageSize().getWidth() - pdf.leftMargin()
                            - pdf.rightMargin() - indentation) / img.getWidth()) * 100;

                    img.scalePercent(scaler);
                    if (pdf.add(img)) filesAdded++;
                }

            } catch (IOException ex) {
                throw ex;
            }

            pdf.close();

        } catch (FileNotFoundException | DocumentException e1) {
            throw e1;
        }


    }

}