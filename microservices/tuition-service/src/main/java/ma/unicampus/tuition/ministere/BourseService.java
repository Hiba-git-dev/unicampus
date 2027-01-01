package ma.unicampus.tuition.ministere;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

/** Côté client du contrat SOAP : mêmes noms et même espace de noms que le WSDL du Ministère. */
@WebService(name = "BourseService", targetNamespace = "http://ministere.ma/bourses")
public interface BourseService {

    @WebMethod
    @WebResult(name = "statut")
    StatutBourse consulterBourse(@WebParam(name = "cne") String cne, @WebParam(name = "annee") int annee);
}
