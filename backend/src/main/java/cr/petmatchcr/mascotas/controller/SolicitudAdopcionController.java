package cr.petmatchcr.mascotas.controller;

import cr.petmatchcr.mascotas.dto.SolicitudAdopcionDTO;
import cr.petmatchcr.mascotas.mapper.SolicitudAdopcionMapper;
import cr.petmatchcr.mascotas.model.SolicitudAdopcion;
import cr.petmatchcr.mascotas.service.SolicitudAdopcionService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/solicitudes-adopcion")
@Slf4j
public class SolicitudAdopcionController {

    private final SolicitudAdopcionMapper solicitudAdopcionMapper;
    private final SolicitudAdopcionService solicitudAdopcionService;

    public SolicitudAdopcionController(SolicitudAdopcionMapper solicitudAdopcionMapper, SolicitudAdopcionService solicitudAdopcionService) {
        this.solicitudAdopcionMapper = solicitudAdopcionMapper;
        this.solicitudAdopcionService = solicitudAdopcionService;
    }

    @GetMapping
    public List<SolicitudAdopcionDTO> findAll() {
        log.info("Listando las solicitudes");
        return solicitudAdopcionMapper.toDto(solicitudAdopcionService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudAdopcionDTO> findById(@PathVariable("id") UUID solicitudAdopcionId) {
        log.info("Buscando la solicitud por ID");
        return ResponseEntity.of(solicitudAdopcionService.findById(solicitudAdopcionId).map(solicitudAdopcionMapper::toDto));
    }

    @PostMapping({"", "/"})
    public ResponseEntity<SolicitudAdopcionDTO> create(@Valid @RequestBody SolicitudAdopcionDTO solicitudAdopcionDto) {
        var resultado = solicitudAdopcionService.create(
                solicitudAdopcionMapper.toEntity(solicitudAdopcionDto)
        );

        var solicitud = resultado.solicitud();
        var respuesta = solicitudAdopcionMapper.toDto(solicitud);

        if(!resultado.creada()) {
            return ResponseEntity.ok(respuesta);
        }

        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("api/v1/solicitudes-adopcion/{id}")
                .buildAndExpand(solicitud.getSolicitudAdopcionId())
                .toUri();

        return ResponseEntity.created(location).body(respuesta);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SolicitudAdopcionDTO> update(
            @PathVariable("id") UUID solicitudAdopcionId,
            @Valid @RequestBody SolicitudAdopcionDTO solicitudAdopcionDto) {
        var datos = solicitudAdopcionMapper.toEntity(solicitudAdopcionDto);
        var resultado = solicitudAdopcionService.update(
                solicitudAdopcionId,
                datos,
                solicitudAdopcionDto.version()
        );
        return ResponseEntity.of(
                resultado.map(solicitudAdopcionMapper::toDto)
        );
    }

    @DeleteMapping("/{id}/cancelacion")
    public ResponseEntity<Void> cancelar(@PathVariable("id") UUID id, @RequestParam Integer versionEsperada) {
        log.info("Eliminando la solicitud por ID");
        solicitudAdopcionService.cancelar(id, versionEsperada);
        return ResponseEntity.noContent().build();
    }
}