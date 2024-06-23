package dk.bpas.wfmarchive.service

import com.haulmont.addon.bproc.entity.JobData
import com.haulmont.addon.bproc.query.DeadLetterJobDataQuery
import com.haulmont.addon.bproc.service.BprocManagementService
import com.haulmont.cuba.core.app.EmailerAPI
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.EmailInfo
import com.haulmont.cuba.core.global.EmailInfoBuilder
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.text.SimpleDateFormat

@Service(DeadLetterMonitorService.NAME)
public class DeadLetterMonitorServiceBean implements DeadLetterMonitorService {

    @Inject
    BprocManagementService bprocManagementService

    @Inject
    EmailerAPI emailerAPI
    @Inject
    Configuration configuration


    @Override
    def informIfDeadLetter(String nYoungerThanDays) {
        DeadLetterJobDataQuery query = bprocManagementService.createDeadLetterJobDataQuery();

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, -1 * nYoungerThanDays.toInteger()); // subtract 4 days
        Date fromDateTime = cal.getTime();

        def count = 0;

        if (query) {
            List<String> jobDataList = []  // Create a list to store job details
            def format = new SimpleDateFormat("dd-MM-yyyy hh:mm:ss")
            query.list().each {JobData jobdata ->
                Date createTime = jobdata.createTime
                if (createTime.after(fromDateTime)) {   // Compare createTime with fromDateTime
                    count += 1;    // Increase count if the JobData is younger than 4 days

                    String exceptionMessage = jobdata.getExceptionMessage()
                    String jobTenant = jobdata.getTenantId()
                    String formattedTime = format.format(createTime)

                    jobDataList.add("<li>Job Tenant: $jobTenant, Create Time: $formattedTime, Exception Message: $exceptionMessage</li>")
                }
            }

            // Forming HTML Body
            String emailBody = "<ul> ${jobDataList.join('')} </ul>"

            if (count > 0) {
                EmailInfo emailInfo = EmailInfoBuilder.create()
                        .setAddresses("support@bpas.dk")
                        .setCaption("There are ${count} new processes in the deadletter queue - Please inspect them")
                        .setFrom(null)
                        .setBodyContentType("text/html; charset=UTF-8")
                        .setBody(emailBody)
                        .build()
                emailerAPI.sendEmailAsync(emailInfo)
                return "There are ${count} new processes in the deadletter queue - Please inspect them"
            }
        }
        return "There are no new processes in the deadletter queue"
    }

    @Override
    def retryDeadLetter() {

        DeadLetterJobDataQuery query = bprocManagementService.createDeadLetterJobDataQuery();

        def count = 0

        if (query) {

            query.list().each {JobData jobData ->

                bprocManagementService.moveDeadLetterJobToExecutableJob(jobData.getId())

                count = count + 1

            }

            return "${count} processes was restarted from the deadletter jobqueue"

        }

        return ""

    }
}