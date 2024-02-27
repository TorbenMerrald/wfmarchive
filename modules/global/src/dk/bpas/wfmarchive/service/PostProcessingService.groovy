package dk.bpas.wfmarchive.service

import java.time.LocalDate;

public interface PostProcessingService {
    String NAME = "wfmarchive_PostProcessingService";

    def SelectSql(String sql)

    def SendDataToA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String KREDNR_NUM, String KREDFAKNR, LocalDate INVDATE_DATE, String PURNO_NUM, String TOTAL_NUM, String APPROVER, String FIKART, String FIKID)

    def SendProcessedDocumentToA4(String TENANT, String ARKIV, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String FLOWNAME, String DOCTYPE, String ORIGIN, String UNIQUEID_NUM, String AGREEMENTID, String GUID)

    def SendProcessedDocumentToA4(String ARKIV, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String FLOWNAME, String DOCTYPE, String ORIGIN, String UNIQUEID_NUM, String AGREEMENTID)

    def SendEDIDataToA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KREDNR_NUM, String KREDFAKNR, LocalDate INVDATE_DATE)

    def HentDataFraA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String WORKFLOW, String AGREEMENTID, String APPROVER, String FELTREKV)

    def HentFinansDataFraA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String BARCODE)

    def HentBarcodeForEDIFakturaer(String ARKIV, String KONCRN_NUM, String FIRMA_NUM, String KREDNR_NUM, String KREDFAKNR, LocalDate INVDATE_DATE)

}