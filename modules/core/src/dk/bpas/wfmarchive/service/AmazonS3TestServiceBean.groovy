package dk.bpas.wfmarchive.service

import org.bson.types.ObjectId
import org.springframework.stereotype.Service

import javax.inject.Inject

@Service(AmazonS3TestService.NAME)
public class AmazonS3TestServiceBean implements AmazonS3TestService {


    @Inject
    AmazonS3Service amazonS3Service

    @Override
    def saveTestFile() {

        ObjectId objectId = new ObjectId()

        String testdata = "Dette er nogle testdata";

        amazonS3Service.saveFile("RJL/RJX/${objectId.toString()}-file.txt", "text/plain", testdata.getBytes())
    }

}