package dk.bpas.wfmarchive.listeners;

import com.haulmont.cuba.core.TransactionalDataManager;
import com.haulmont.cuba.core.app.events.AttributeChanges;
import com.haulmont.cuba.core.entity.contracts.Id
import com.haulmont.cuba.core.global.DataManager;
import dk.bpas.wfmarchive.entity.ArchivingEvents
import groovy.util.logging.Slf4j;

import java.util.UUID;

import com.haulmont.cuba.core.app.events.EntityChangedEvent;
import dk.bpas.wfmarchive.entity.DocumentFields;
import org.springframework.stereotype.Component;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.inject.Inject;

@Component("wfmarchive_ArchivingEventsChangedListener")
@Slf4j
public class ArchivingEventsChangedListener {


    @Inject
    DataManager dataManager


    @TransactionalEventListener
    public void afterCommit(EntityChangedEvent<ArchivingEvents, UUID> event) {

        DocumentFields documentKeyField;
        DocumentFields documentDescField;
        DocumentFields documentOrgField;

        if (event.getType() != EntityChangedEvent.Type.DELETED) {

            removeKeyFieldRequired(event, "keyfield")
            //  removeKeyFieldRequired(event, "descfield")
            //  removeKeyFieldRequired(event, "orgfield")

            // Setting a new field to be required
            documentKeyField = dataManager.load(ArchivingEvents.class).id(event.getEntityId().value)
                    .view("archivingEvents-view")
                    .one().getKeyfield()

            if (documentKeyField) {
                documentKeyField.required = true
                dataManager.commit(documentKeyField)
            }

            documentDescField = dataManager.load(ArchivingEvents.class).id(event.getEntityId().value)
                    .view("archivingEvents-view")
                    .one()
                    .getDescfield();

            if (documentDescField) {
                documentDescField.required = true
                dataManager.commit(documentDescField)
            }

            documentOrgField = dataManager.load(ArchivingEvents.class).id(event.getEntityId().value)
                    .view("archivingEvents-view")
                    .one()
                    .getOrgfield()

            if (documentOrgField) {
                documentOrgField.required = true
                dataManager.commit(documentOrgField)
            }


        }

        // else {
        /*   Id<Order, UUID> orderId = event.getChanges().getOldReferenceId("order");
           order = txDm.load(orderId).one();*/
        // }

        /*   long count = txDm.load(OrderLine.class)
                   .query("select o from sales_OrderLine o where o.order = :order")
                   .parameter("order", order)
                   .view("orderLine-with-product")
                   .list().stream()
                   .filter(orderLine -> Boolean.TRUE.equals(orderLine.getProduct().getSpecial()))
                   .count();

           order.setNumberOfSpecialProducts((int) count);*/

        //  txDm.save(order);
    }


    /*   @EventListener
       public void beforeCommit(EntityChangedEvent<ArchivingEvents, UUID> event) {
   
   
           DocumentFields documentKeyField;
           DocumentFields documentDescField;
           DocumentFields documentOrgField;
   
           if (event.getType() != EntityChangedEvent.Type.DELETED) {
   
               removeKeyFieldRequired(event, "keyfield")
               removeKeyFieldRequired(event, "descfield")
               removeKeyFieldRequired(event, "orgfield")
   
               // Setting a new field to be required
               documentKeyField = txDm.load(event.getEntityId())
                       .view("archivingEvents-view")
                       .one()
                       .getKeyfield();
   
               if (documentKeyField) {
                   documentKeyField.required = true
                   txDm.save(documentKeyField)
               }
   
               documentDescField = txDm.load(event.getEntityId())
                       .view("archivingEvents-view")
                       .one()
                       .getDescfield();
   
               if (documentDescField) {
                   documentDescField.required = true
                   txDm.save(documentDescField)
               }
   
               documentOrgField = txDm.load(event.getEntityId())
                       .view("archivingEvents-view")
                       .one()
                       .getOrgfield();
   
               if (documentOrgField) {
                   documentOrgField.required = true
                   txDm.save(documentOrgField)
               }
   
   
           }
   
           // else {
           *//*   Id<Order, UUID> orderId = event.getChanges().getOldReferenceId("order");
              order = txDm.load(orderId).one();*//*
           // }
   
           *//*   long count = txDm.load(OrderLine.class)
                      .query("select o from sales_OrderLine o where o.order = :order")
                      .parameter("order", order)
                      .view("orderLine-with-product")
                      .list().stream()
                      .filter(orderLine -> Boolean.TRUE.equals(orderLine.getProduct().getSpecial()))
                      .count();
   
              order.setNumberOfSpecialProducts((int) count);*//*
   
           //  txDm.save(order);
       }*/

    def removeKeyFieldRequired(EntityChangedEvent<ArchivingEvents, UUID> event, String attributeName) {
// If a required keyfield is no longer used, then remove the required status of the field
        AttributeChanges changes = event.getChanges();
        if (changes.isChanged(attributeName)) {
            Id<DocumentFields, UUID> oldKeyFieldId = changes.getOldReferenceId(attributeName)
            if (oldKeyFieldId) {

                DocumentFields oldField = dataManager.load(DocumentFields.class).id(oldKeyFieldId.value).one()

                def usedInEvents = dataManager.load(ArchivingEvents.class)
                // .query("select e from wfmarchive_ArchivingEvents e where e.keyfield.id=:keyfield or e.descfield.id=:descfield or e.orgfield.id=:orgfield")
                        .query("select e from wfmarchive_ArchivingEvents e where e.keyfield.id=:keyfield")
                        .view("archivingEvents-view")
                        .parameter("keyfield", oldField.id)
                //   .parameter("descfield", oldField.id)
                //   .parameter("orgfield", oldField.id)
                        .list()

                log.info(usedInEvents.size().toString())

                if (!usedInEvents) {

                    oldField.required = false
                    dataManager.commit(oldField)

                }

            }
        }

    }
}