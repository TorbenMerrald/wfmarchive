package dk.bpas.wfmarchive.pojos


class MongoTempDocument implements Serializable {

    String id
    String mimetype
    String filename
    ArrayList<Field> mongoFields

}
