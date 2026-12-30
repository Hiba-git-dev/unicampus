package ma.unicampus.core.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;

public class ForcageValideValidator implements ConstraintValidator<ForcageValide, InscriptionRequest> {

    public static final int LONGUEUR_MIN_JUSTIFICATION = 10;

    @Override
    public boolean isValid(InscriptionRequest value, ConstraintValidatorContext context) {
        if (value == null || !value.forceeParResponsable()) {
            return true;
        }
        String justification = value.justificationForcage();
        return justification != null && justification.trim().length() >= LONGUEUR_MIN_JUSTIFICATION;
    }
}
