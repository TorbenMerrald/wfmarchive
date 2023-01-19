package dk.bpas.wfmarchive.web.screens.comments

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.components.RichTextArea
import com.haulmont.cuba.gui.components.Table
import com.haulmont.cuba.gui.components.TextArea
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.screen.*
import com.haulmont.cuba.security.global.UserSession
import dk.bpas.wfmarchive.service.MongoService
import groovy.util.logging.Slf4j
import org.bson.Document

import javax.inject.Inject

@UiController("wfmarchive_CommentsScreen")
@UiDescriptor("comments-screen.xml")
@LoadDataBeforeShow(false)
@Slf4j
@DialogMode(width = "75%")
class CommentsScreen extends Screen {

    String database
    String documentid
    String wfcomment

    @Inject
    MongoService mongoService

    @Inject
    KeyValueCollectionContainer commentsDc

    @Inject
    KeyValueCollectionLoader commentsDl

    @Inject
    Table commentsTable
    @Inject
    Messages messages
    @Inject
    UserSession userSession
    @Inject
    TextArea<String> newComment
    @Inject
    RichTextArea wfComment


    @Install(to = "commentsDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> commentsDlLoadDelegate(ValueLoadContext valueLoadContext) {

        List<KeyValueEntity> keyValueEntityList = []

        // Get this 1 document
        Document doc = mongoService.getMongoDataOne(database, documentid)

        if (!doc) {
            throw new RuntimeException("The documentid was not found in the database")
        }

        // Only interested in the comments AND the wfComments
        def commentsData = doc.get("comments")

        Document metaData = doc.get("metadata") as Document
        if (metaData.getString("wfcomment")) {
            wfcomment = metaData.get("wfcomment") as String
        }


        commentsData.each {Document comment ->

            log.info(comment.toString())

            KeyValueEntity entity = new KeyValueEntity()

            comment.keySet().each {key ->

                // Objektets type
                def o = comment.get(key)

                switch (o.getClass().getSimpleName()) {
                    case "String":
                        entity.setValue(key, comment.getString(key).toString())
                        break
                    case "Double":
                        entity.setValue(key, comment.getDouble(key))
                        break
                    case "Date":
                        entity.setValue(key, comment.getDate(key))
                        break
                    default:
                        entity.setValue(key, comment.get(key).toString())
                        break
                }

            }

            keyValueEntityList.add(entity)

        }

        keyValueEntityList.sort {
            it.getValue("createdDate")
        }
        return keyValueEntityList.reverse(true)


    }


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        commentsDc.addProperty("createdDate", Date.class)
        commentsTable.addColumn(new Table.Column(commentsDc.getEntityMetaClass().getPropertyPath("createdDate"), messages.getMessage(getClass(), "createdDate")))

        commentsDc.addProperty("comment", String.class)
        def commentCol = new Table.Column(commentsDc.getEntityMetaClass().getPropertyPath("comment"), messages.getMessage(getClass(), "comment"))
        commentsTable.addColumn(commentCol)

        commentsDc.addProperty("author", String.class)
        commentsTable.addColumn(new Table.Column(commentsDc.getEntityMetaClass().getPropertyPath("author"), messages.getMessage(getClass(), "author")))

        commentsDl.load()

        wfComment.setValue(wfcomment)

    }


    public void onBtnCancelClick() {

        this.close(StandardOutcome.CLOSE)

    }

    public void onBtnSaveClick() {

        mongoService.addCommentToDocument(database, documentid, newComment.value, userSession.user.name)
        this.close(StandardOutcome.CLOSE)

    }
}