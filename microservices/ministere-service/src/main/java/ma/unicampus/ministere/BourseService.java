package ma.unicampus.ministere;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

/** Contrat SOAP : le WSDL est produit à partir de cette interface. */
@WebService(name = "BourseService", targetNamespace = "http://ministere.ma/bourses")
public interface BourseService {

    @WebMethod
    @WebResult(name = "statut")
    StatutBourse consulterBourse(@WebParam(name = "cne") String cne, @WebParam(name = "annee") int annee);
}
