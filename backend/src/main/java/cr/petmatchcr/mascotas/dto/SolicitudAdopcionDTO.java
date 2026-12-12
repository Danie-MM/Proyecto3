package cr.petmatchcr.mascotas.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record SolicitudAdopcionDTO(
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    UUID solicitudAdopcionId,
    UUID mascotaId,
    @NotBlank(message = "La motivación es un dato obligatorio.")
    @Size(min = 20, max = 1000, message = "La motivación debe tener entre 20 y 1000 caracteres.")
    String motivacion,
    @NotBlank(message = "El tipo de contacto es obligatorio.")
    @Pattern(regexp = "CORREO|TELEFONO", message = "El tipo de contacto debe ser CORREO o TELEFONO.")
    String tipoContacto,
    @NotBlank(message = "El contacto es obligatorio.")
    @Size(max = 254, message = "El contacto no puede superar 254 caracteres.")
    String contacto,
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @AssertTrue(message = "Debe autorizar el contacto para enviar la solicitud.")
    boolean autorizarContacto,
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    LocalDateTime contactoAutorizadoEn,
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    String motivoUltimaDecision,
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    String estado,
    Integer version
) {

    @JsonIgnore
    @AssertTrue(message = "El formato del contacto no es válido.")
    public boolean isValid() {
        if(contacto == null || contacto.isBlank()) {
            return true;
        }

        if("CORREO".equals(tipoContacto)) {
            return contacto.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
        }

        if("TELEFONO".equals(tipoContacto)) {
            return contacto.matches(  "^(\\+506\\s?)?[0-9]{4}-?[0-9]{4}$");
        }

        return true;
    }

}
