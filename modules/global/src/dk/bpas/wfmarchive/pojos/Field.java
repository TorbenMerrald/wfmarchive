package dk.bpas.wfmarchive.pojos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlText;

import java.io.Serializable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

@JacksonXmlRootElement(localName = "field")
public class Field implements Serializable {

    @JacksonXmlProperty(isAttribute = true)
    private String type;
    @JacksonXmlProperty(isAttribute = true)
    private String name;

    @JacksonXmlProperty(isAttribute = true)
    private Boolean decodeuri;

    @JacksonXmlText()
    private Object value;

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
