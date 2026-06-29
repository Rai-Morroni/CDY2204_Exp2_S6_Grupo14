package com.transportes.guiadespacho.service;

import com.transportes.guiadespacho.dto.GuiaDespachoRequest;
import com.transportes.guiadespacho.exception.GuiaNotFoundException;
import com.transportes.guiadespacho.model.GuiaDespacho;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class GuiaDespachoService {

    private final S3StorageService s3StorageService;
    private final PdfGeneratorService pdfGeneratorService;

    public GuiaDespachoService(S3StorageService s3StorageService, PdfGeneratorService pdfGeneratorService) {
        this.s3StorageService = s3StorageService;
        this.pdfGeneratorService = pdfGeneratorService;
    }

    /**
     * Crea una guia de despacho: genera el PDF y sube tanto el documento
     * como sus metadatos a S3.
     */
    public GuiaDespacho crearGuia(GuiaDespachoRequest request) {
        GuiaDespacho guia = new GuiaDespacho();
        guia.setId(UUID.randomUUID().toString());
        guia.setNumeroPedido(request.getNumeroPedido());
        guia.setTransportista(request.getTransportista());
        guia.setFecha(request.getFecha());
        guia.setDestinatario(request.getDestinatario());
        guia.setDireccionEntrega(request.getDireccionEntrega());
        guia.setDetallePedido(request.getDetallePedido());
        guia.setEstado("GENERADA");
        guia.setFechaCreacion(LocalDateTime.now());
        guia.setFechaActualizacion(LocalDateTime.now());

        byte[] pdf = pdfGeneratorService.generar(guia);
        s3StorageService.guardarGuia(guia, pdf);

        return guia;
    }

    public GuiaDespacho obtenerGuia(String id) {
        GuiaDespacho guia = s3StorageService.obtenerMetadata(id);
        if (guia == null) {
            throw new GuiaNotFoundException(id);
        }
        return guia;
    }

    /**
     * Devuelve el PDF de la guia para el endpoint de descarga.
     */
    public byte[] descargarPdf(String id) {
        // Aseguramos que la guia exista antes de intentar bajar el archivo.
        obtenerGuia(id);
        byte[] pdf = s3StorageService.obtenerPdf(id);
        if (pdf == null) {
            throw new GuiaNotFoundException(id);
        }
        return pdf;
    }

    public GuiaDespacho actualizarGuia(String id, GuiaDespachoRequest request) {
        GuiaDespacho guia = obtenerGuia(id);

        guia.setNumeroPedido(request.getNumeroPedido());
        guia.setTransportista(request.getTransportista());
        guia.setFecha(request.getFecha());
        guia.setDestinatario(request.getDestinatario());
        guia.setDireccionEntrega(request.getDireccionEntrega());
        guia.setDetallePedido(request.getDetallePedido());
        guia.setEstado("ACTUALIZADA");
        guia.setFechaActualizacion(LocalDateTime.now());

        byte[] pdf = pdfGeneratorService.generar(guia);
        s3StorageService.guardarGuia(guia, pdf);

        return guia;
    }

    public void eliminarGuia(String id) {
        obtenerGuia(id); // valida que exista, sino lanza GuiaNotFoundException
        s3StorageService.eliminarGuia(id);
    }

    /**
     * Consulta guias filtrando opcionalmente por transportista y/o fecha.
     * Si ambos parametros vienen nulos, retorna todas las guias.
     */
    public List<GuiaDespacho> consultarGuias(String transportista, LocalDate fecha) {
        return s3StorageService.listarTodasLasGuias().stream()
                .filter(g -> transportista == null || transportista.isBlank()
                        || transportista.equalsIgnoreCase(g.getTransportista()))
                .filter(g -> fecha == null || fecha.equals(g.getFecha()))
                .toList();
    }
}
