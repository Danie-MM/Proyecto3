package cr.petmatchcr.comun;

import org.springframework.data.domain.Page;
import java.util.List;

public record PaginaRespuesta<T>(
        List<T> elementos,
        int pagina,
        int limite,
        long totalElementos
) {
    public static <T> PaginaRespuesta<T> desde(Page<T> page) {
        return new PaginaRespuesta<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements()
        );
    }
}