package dk.bpas.wfmarchive.service

import com.haulmont.addon.bproc.service.BprocRuntimeService
import dk.bpas.wfmarchive.config.ISeriesConfig
import groovy.sql.Sql
import org.apache.commons.lang3.ObjectUtils
import org.flowable.common.engine.api.FlowableException
import org.slf4j.Logger
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.sql.Connection
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Service(PostProcessingService.NAME)
public class PostProcessingServiceBean implements PostProcessingService {

    @Inject
    SqlDataService sqlDataService
    @Inject
    Logger log
    @Inject
    ISeriesConfig iSeriesConfig
    @Inject
    BprocRuntimeService bprocRuntimeService

    @Override
    def SelectSql(String selectSql) {
        def returnValues = [:]

        log.info(selectSql)

        Connection conn = null

        try {
            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_select", selectSql)

            // Now fire
            def record = sql.firstRow(selectSql)
            if (record) {
                record.each {field ->
                    returnValues.put(field.key, field.value)
                }
            }

            return returnValues

        }

        catch (RuntimeException ex) {
            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }
    }

    @Override
    def SendDataToA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String KREDNR_NUM, String KREDFAKNR, LocalDate INVDATE_DATE, String PURNO_NUM, String TOTAL_NUM, String APPROVER, String FIKART, String FIKID) {

        def returnValues = [:]

        Connection conn = null

        try {

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
            String INVDATE_NUM = INVDATE_DATE.format(formatter)


            if (!PURNO_NUM) PURNO_NUM = "0"
            if (!APPROVER) APPROVER = ""
            if (!FIKART) FIKART = ""
            if (!FIKID) FIKID = ""

            if (!ObjectUtils.allNotNull([ARKIV, ITEMTYPE, ITEMNBR_NUM, KONCRN_NUM, FIRMA_NUM, KREDNR_NUM, KREDFAKNR, INVDATE_NUM, PURNO_NUM, TOTAL_NUM, APPROVER, FIKART, FIKID])) {
                throw new RuntimeException("One of the parameters is null - You seem to have forgotten to map a parameter")
            }


            String procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA43RB ('${ARKIV}', '${ITEMTYPE}', ${ITEMNBR_NUM}, ${KONCRN_NUM}, ${FIRMA_NUM}, ${KREDNR_NUM}, '${KREDFAKNR}', ${INVDATE_NUM}, ${PURNO_NUM}, ${TOTAL_NUM}, '${APPROVER}', '${FIKART}', '${FIKID}')"

            log.info(procedure)


            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_spea43rb", procedure)

            // Now fire
            def update = sql.rows(procedure)
            if (update.size() == 0) {
                throw new RuntimeException("Fejl opstået ved kald af - ${procedure}")
            }

            update.each {row ->
                returnValues.put("returkode", row.returkode.trim())
                returnValues.put("errormessage", row.fejltext.trim())
            }

            return returnValues

        }

        catch (RuntimeException ex) {
            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }
    }

    @Override
    def SendProcessedDocumentToA4(String ARKIV, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String FLOWNAME, String DOCTYPE, String ORIGIN, String UNIQUEID_NUM, String AGREEMENTID) {
        SendProcessedDocumentToA4("", ARKIV, KONCRN_NUM, FIRMA_NUM, BARCODE, FLOWNAME, DOCTYPE, ORIGIN, UNIQUEID_NUM, AGREEMENTID, "")
    }

    @Override
    def SendProcessedDocumentToA4(String TENANT, String ARKIV, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String FLOWNAME, String DOCTYPE, String ORIGIN, String UNIQUEID_NUM, String AGREEMENTID, String GUID) {

        def returnValues = [:]

        Connection conn = null

        try {

            if (!TENANT) TENANT = ""
            if (!FLOWNAME) FLOWNAME = ""
            if (!DOCTYPE) DOCTYPE = ""
            if (!ORIGIN) ORIGIN = ""
            if (!AGREEMENTID) AGREEMENTID = ""
            if (!GUID) GUID = ""

            if (!ObjectUtils.allNotNull([ARKIV, KONCRN_NUM, FIRMA_NUM, BARCODE, UNIQUEID_NUM])) {
                throw new RuntimeException("One of the parameters is null - You seem to have forgotten to map a parameter")
            }

            String procedure
            if (TENANT.equalsIgnoreCase("") && GUID.equalsIgnoreCase("")) {
                // Old version used by jem&fix - without tenant and guid
                log.info("Old version of stored procedure is being called - without tenant and guid")
                procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA98RA ('${ARKIV}', ${KONCRN_NUM}, ${FIRMA_NUM}, '${BARCODE}', '${FLOWNAME}', '${DOCTYPE}', '${ORIGIN}', ${UNIQUEID_NUM}, '${AGREEMENTID}')"
            } else {
                // New version used by xl-byg - contains tenant and guid
                procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA98RA ('${TENANT}', '${ARKIV}', ${KONCRN_NUM}, ${FIRMA_NUM}, '${BARCODE}', '${FLOWNAME}', '${DOCTYPE}', '${ORIGIN}', ${UNIQUEID_NUM}, '${AGREEMENTID}', '${GUID}')"
            }

            log.info(procedure)

            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_spea98ra", procedure)

            // Now fire
            def update = sql.rows(procedure)
            if (update.size() == 0) {
                throw new RuntimeException("Fejl opstået ved kald af - ${procedure}")
            }

            update.each {row ->
                // Be sure to catch the situation where an error could occur due to security issues
                if (row.returkode.trim() == "0") {
                    log.warn("returkode: " + row.returkode.trim())
                    log.warn("errormessage: " + row.fejltext.trim())
                    throw new RuntimeException("An error occurred during call of the stored procedure - ${procedure}")
                }
                returnValues.put("returkode", row.returkode.trim())
                returnValues.put("errormessage", row.fejltext.trim())
            }

            return returnValues

        }

        catch (RuntimeException ex) {
            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }
    }

    @Override
    def SendEDIDataToA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KREDNR_NUM, String KREDFAKNR, LocalDate INVDATE_DATE) {

        def returnValues = [:]

        Connection conn = null

        try {

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
            String INVDATE_NUM = INVDATE_DATE.format(formatter)

            if (!ObjectUtils.allNotNull([ARKIV, ITEMTYPE, ITEMNBR_NUM, KREDNR_NUM, KREDFAKNR, INVDATE_NUM])) {
                throw new RuntimeException("One of the parameters is null - You seem to have forgotten to map a parameter")
            }


            String procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA43RA ('${ARKIV}', '${ITEMTYPE}', ${ITEMNBR_NUM}, ${KREDNR_NUM}, '${KREDFAKNR}', ${INVDATE_NUM})"

            log.info(procedure)


            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_spea43ra", procedure)

            // Now fire
            def update = sql.rows(procedure)
            if (update.size() == 0) {
                throw new RuntimeException("Fejl opstået ved kald af - ${procedure}")
            }

            update.each {row ->
                returnValues.put("returkode", row.returkode.trim())
                returnValues.put("errormessage", row.fejltext.trim())
            }

            return returnValues

        }

        catch (RuntimeException ex) {
            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }
    }

    @Override
    def HentDataFraA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String BARCODE, String WORKFLOW, String AGREEMENTID, String APPROVER, String FELTREKV) {

        def returnValues = [:]

        if (!BARCODE) BARCODE = ""
        if (!AGREEMENTID) AGREEMENTID = ""
        if (!WORKFLOW) WORKFLOW = ""
        if (!APPROVER) APPROVER = ""
        if (!FELTREKV) FELTREKV = ""

        String procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA41RA ('${ARKIV}', '${ITEMTYPE}', ${ITEMNBR_NUM}, ${KONCRN_NUM}, ${FIRMA_NUM}, '${BARCODE}', '${WORKFLOW}', '${AGREEMENTID}', '${APPROVER}', '${FELTREKV}')"

        log.info(procedure)

        Connection conn = null

        try {
            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_spea41ra", procedure)

            // Now fire
            def update = sql.rows(procedure)
            if (update.size() == 0) {
                throw new RuntimeException("Fejl opstået ved kald af - ${procedure}")
            }

            update.each {row ->
                returnValues.put("returkode", row.returkode.trim())
                returnValues.put("errormessage", row.fejltext.trim())
                returnValues.put("wfmvalues", row.wfmvalues.trim())
            }

            return returnValues

        }

        catch (RuntimeException ex) {

            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }

    }

    @Override
    def HentFinansDataFraA4(String ARKIV, String ITEMTYPE, String ITEMNBR_NUM, String KONCRN_NUM, String FIRMA_NUM, String BARCODE) {

        def returnValues = [:]

        if (!BARCODE) BARCODE = ""

        if (!ObjectUtils.allNotNull([ARKIV, ITEMTYPE, ITEMNBR_NUM, KONCRN_NUM, FIRMA_NUM, BARCODE])) {
            throw new RuntimeException("One of the parameters is null - You seem to have forgotten to map a parameter")
        }

        String procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA41RB ('${ARKIV}', '${ITEMTYPE}', ${ITEMNBR_NUM}, ${KONCRN_NUM}, ${FIRMA_NUM}, '${BARCODE}')"

        log.info(procedure)

        Connection conn = null

        try {
            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_spea41rb", procedure)

            // Now fire
            def update = sql.rows(procedure)
            if (update.size() == 0) {
                throw new RuntimeException("Fejl opstået ved kald af - ${procedure}")
            }

            update.each {row ->
                returnValues.put("returkode", row.returkode.trim())
                returnValues.put("errormessage", row.fejltext.trim())
                returnValues.put("wfmvalues", row.wfmvalues.trim())
            }

            return returnValues

        }

        catch (RuntimeException ex) {

            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }

    }

    @Override
    def HentBarcodeForEDIFakturaer(String ARKIV, String KONCRN_NUM, String FIRMA_NUM, String KREDNR_NUM, String KREDFAKNR, LocalDate INVDATE_DATE) {

        def returnValues = [:]

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
        String INVDATE_NUM = INVDATE_DATE.format(formatter)

        if (!ObjectUtils.allNotNull([ARKIV, KONCRN_NUM, FIRMA_NUM, KREDNR_NUM, KREDFAKNR, INVDATE_NUM])) {
            throw new RuntimeException("One of the parameters is null - You seem to have forgotten to map a parameter")
        }

        String procedure = "call ${iSeriesConfig.storedProceduresLibrary.trim()}.SPEA99RA ('${ARKIV}', ${KONCRN_NUM}, ${FIRMA_NUM}, ${KREDNR_NUM}, '${KREDFAKNR}', ${INVDATE_NUM})"

        log.info(procedure)

        Connection conn = null

        try {
            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            returnValues.put("procedure_spea99ra", procedure)

            // Now fire
            def update = sql.rows(procedure)
            if (update.size() == 0) {
                throw new RuntimeException("Fejl opstået ved kald af - ${procedure}")
            }

            update.each {row ->
                returnValues.put("returkode", row.returkode.trim())
                returnValues.put("errormessage", row.fejltext.trim())
                returnValues.put("wfmvalues", row.wfmvalues.trim())
            }

            return returnValues

        }

        catch (RuntimeException ex) {

            throw new FlowableException(ex.getMessage())
        }

        finally {
            conn?.close()
        }

    }
}