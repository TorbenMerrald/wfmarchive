package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.GlobalConfig
import com.haulmont.cuba.core.global.TimeSource
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.nio.file.FileStore
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes

@Slf4j
@Service(CleanUpAgentService.NAME)
public class CleanUpAgentServiceBean implements CleanUpAgentService {

    @Inject
    GlobalConfig globalConfig

    @Inject
    protected TimeSource timeSource;

    @Override
    def DeleteTempFiles(String nDaysOld) {
        return deleteOldFiles(new File(globalConfig.getTempDir()), nDaysOld.toInteger())
    }

    @Override
    def DeleteLogFiles(String nDaysOld) {
        return deleteOldFiles(new File(globalConfig.getLogDir()), nDaysOld.toInteger())
    }

    def deleteOldFiles(File dir, int daysOld) {
        def currentTime = System.currentTimeMillis()
        def threeDaysMillis = daysOld * 24 * 60 * 60 * 1000
        def totalSizeInBytes = 0L  // To store the total size of deleted files in bytes

        dir.eachFileRecurse {file ->
            if (file.isFile()) {
                def attrs = Files.readAttributes(file.toPath(), BasicFileAttributes.class)
                def fileTime = attrs.creationTime().toMillis()

                if (currentTime - fileTime > threeDaysMillis) {
                    // println "Deleting ${file.name}"
                    totalSizeInBytes += file.length()
                    file.delete()
                }
            }
        }

        def totalSizeInMB = totalSizeInBytes / (1024 * 1024)  // Convert total size to megabytes

        // log free disk space
        FileStore store = Files.getFileStore(dir.toPath())
        long freeSpace = store.getUsableSpace() / (1024 * 1024) // in MB

        return "Total size of deleted files: ${totalSizeInMB} MB. Free space left on the disk: ${freeSpace} MB"
    }
}