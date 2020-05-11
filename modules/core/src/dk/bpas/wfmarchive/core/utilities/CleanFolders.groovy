package dk.bpas.wfmarchive.core.utilities

import groovy.time.TimeCategory
import groovy.util.logging.Slf4j
import org.apache.camel.Exchange
import org.apache.commons.io.FileUtils
import org.apache.commons.io.FilenameUtils
import org.apache.commons.io.filefilter.AgeFileFilter
import org.apache.commons.io.filefilter.TrueFileFilter

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.attribute.BasicFileAttributes
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * For each folder with company specific CSV files
 * configuration values are being set, which are
 * then used in the configured routes
 */
@Slf4j
class CleanFolders {

    def main(Exchange exchange, String dir, String nDays) {

        log.info("Processing $dir for $nDays")
        new File(dir).eachFileRecurse { File file ->

            if (file.isFile()) {

                def now = new Date()
                def fileDate = new Date(file.lastModified())

                long diff = now.getTime() - fileDate.getTime();
                def days = TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);

                if (days  > Integer.parseInt(nDays)) {
                    log.info("Deleting old file ${file.name}")
                    file.delete()
                }

            }

        }

    }


}
