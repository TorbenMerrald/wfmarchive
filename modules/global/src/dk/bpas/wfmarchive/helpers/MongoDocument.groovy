package dk.bpas.wfmarchive.helpers


class MongoDocument implements Serializable {

    String id
    String mimetype
    def mongoFields = [:]

}
