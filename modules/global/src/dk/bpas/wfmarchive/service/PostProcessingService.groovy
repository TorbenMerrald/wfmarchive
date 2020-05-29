package dk.bpas.wfmarchive.service;

public interface PostProcessingService {
    String NAME = "wfmarchive_PostProcessingService";

    def SelectSql(String sql)
    def SendDataToA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String KREDNR_NUM, String KREDFAKNR, String INVDATE_NUM, String PURNO_NUM, String TOTAL_NUM, String APPROVER, String FIKART, String FIKID)
    def HentDataFraA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String WORKFLOW, String AGREEMENTID, String APPROVER)
    
}