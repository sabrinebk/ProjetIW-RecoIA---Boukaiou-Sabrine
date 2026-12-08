package com.recoia.bookservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class BookMediaService {
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private final Path root;
    public BookMediaService(@Value("${recoia.storage.upload-dir:./uploads/books}") String directory) throws IOException {
        this.root = Paths.get(directory).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }
    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Le fichier image est vide.");
        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "image" : file.getOriginalFilename());
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null || !ALLOWED.contains(ext.toLowerCase())) throw new IllegalArgumentException("Format image non autorisé. Formats acceptés : jpg, jpeg, png, webp, gif.");
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) throw new IllegalArgumentException("Le fichier envoyé n'est pas une image.");
        String filename = UUID.randomUUID() + "." + ext.toLowerCase();
        Path destination = root.resolve(filename).normalize();
        if (!destination.startsWith(root)) throw new IllegalArgumentException("Nom de fichier invalide.");
        Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
        return "/api/books/media/" + filename;
    }
    public Resource load(String filename) throws MalformedURLException {
        if (filename == null || filename.contains("/") || filename.contains("\\") || filename.contains("..")) throw new IllegalArgumentException("Nom de média invalide.");
        Path file = root.resolve(filename).normalize();
        if (!file.startsWith(root)) throw new IllegalArgumentException("Chemin invalide.");
        Resource resource = new UrlResource(file.toUri());
        if (!resource.exists() || !resource.isReadable()) throw new IllegalArgumentException("Image introuvable.");
        return resource;
    }
}
