package dk.bpas.wfmarchive.pojos;

import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlText;

import java.io.Serializable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@JacksonXmlRootElement(localName = "field")
public class Field implements Serializable {

    @JacksonXmlProperty(isAttribute = true)
    private String type;
    @JacksonXmlProperty(isAttribute = true)
    private String name;

    @JacksonXmlProperty(isAttribute = true)
    @JsonIgnore
    private Boolean decodeuri;

    @JacksonXmlText()
    private Object value;

    /**
     * This field is exclusively used for JSON processing.
     * It is ignored in XML processing thanks to @JsonIgnore.
     */
    @JsonGetter("value")
    @JsonIgnore(false) // Include for JSON
    public Object getJsonValue() {
        if ("Date".equalsIgnoreCase(type)) {
            if (value instanceof Date) {
                // Format date to "yyyy-MM-dd" for JSON
                return new SimpleDateFormat("yyyyMMdd").format((Date) value);
            }
        }
        return value;
    }


    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }


    public Object getValue() {

        // Test that value is not null
        if (value == null) {
            return null;
        } else {

            if (value.getClass().getSimpleName().equals("Double")) {
                return new DecimalFormat("#.##", new DecimalFormatSymbols(Locale.GERMAN)).format((Double) value);
            } else {
                return value;
            }

        }

    }


    @JsonIgnore
    public Object getObjectValue() {

        if (value == null) {
            return null;
        } else {
            return value;
        }

    }

    public void setValue(Object value) {
        this.value = value;
    }


    public Boolean getDecodeuri() {
        return decodeuri;
    }

    public void setDecodeuri(Boolean decodeuri) {
        this.decodeuri = decodeuri;
    }
}
