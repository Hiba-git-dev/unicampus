package ma.unicampus.tuition.ministere;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

@XmlEnum
@XmlType(namespace = "http://ministere.ma/bourses")
public enum StatutBourse {
    TOTALE,
    PARTIELLE,
    AUCUNE
}
