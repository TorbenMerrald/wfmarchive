package dk.bpas.wfmarchive.service

import com.haulmont.addon.bproc.entity.JobData
import com.haulmont.addon.bproc.query.DeadLetterJobDataQuery
import com.haulmont.addon.bproc.service.BprocManagementService
import com.haulmont.cuba.core.app.EmailService
import com.haulmont.cuba.core.app.EmailerAPI
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.EmailInfo
import com.haulmont.cuba.core.global.EmailInfoBuilder
import com.haulmont.cuba.core.global.GlobalConfig;
import org.springframework.stereotype.Service

import javax.inject.Inject;

@Service(DeadLetterMonitorService.NAME)
public class DeadLetterMonitorServiceBean implements DeadLetterMonitorService {

    @Inject
    BprocManagementService bprocManagementService

    @Inject
    EmailerAPI emailerAPI
    @Inject
    Configuration configuration


    @Override
    def informIfDeadLetter() {

        DeadLetterJobDataQuery query = bprocManagementService.createDeadLetterJobDataQuery();

        if (query) {

            def count = query.count()

            if (count) {

                if (count > 0) {

                    EmailInfo emailInfo = EmailInfoBuilder.create()
                            .setAddresses("support@bpas.dk")
                            .setCaption("There are ${ count } processes in the deadletter queue - Please inspect them")
                            .setFrom(null)
                            .setBody("")
                            .build()

                    emailerAPI.sendEmailAsync(emailInfo)

                    return "There are ${ count } processes in the deadletter queue - Please inspect them"

                }

            }


        }


        return ""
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

            return "${ count } processes was restarted from the deadletter jobqueue"

        }

        return ""

    }
}