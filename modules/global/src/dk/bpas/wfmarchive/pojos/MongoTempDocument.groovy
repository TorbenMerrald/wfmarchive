package dk.bpas.wfmarchive.pojos


class MongoTempDocument implements Serializable {

    String id
    String mimetype
    String filename
    String documentType
    Boolean isComments
    ArrayList<Field> mongoFields

}
