package dk.bpas.wfmarchive.helpers


class MongoTempDocument implements Serializable {

    String id
    String mimetype
    def mongoFields = [:]

}
