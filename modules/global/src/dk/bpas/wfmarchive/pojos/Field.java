package dk.bpas.wfmarchive.pojos;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlText;

import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;

@JacksonXmlRootElement(localName = "field")
public class Field implements Serializable {

    @JacksonXmlProperty(isAttribute = true)
    private String type;
    @JacksonXmlProperty(isAttribute = true)
    private String name;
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

        if (value.getClass().getSimpleName().equals("Double")) {
            return new DecimalFormat("#.##", new DecimalFormatSymbols(Locale.GERMAN)).format((Double) value);
        } else {
            return value;
        }

    }

    public void setValue(Object value) {
        this.value = value;
    }



}
