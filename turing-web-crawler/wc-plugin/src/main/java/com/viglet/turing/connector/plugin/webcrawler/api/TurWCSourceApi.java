package com.viglet.turing.connector.plugin.webcrawler.api;

import com.viglet.turing.connector.plugin.webcrawler.TurWCPluginProcess;
import com.viglet.turing.connector.plugin.webcrawler.persistence.model.*;
import com.viglet.turing.connector.plugin.webcrawler.persistence.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/v2/wc/source")
public class TurWCSourceApi {
    private final TurWCSourceRepository turWCSourceRepository;
    private final TurWCAllowUrlRepository turWCAllowUrlRepository;
    private final TurWCNotAllowUrlRepository turWCNotAllowUrlRepository;
    private final TurWCFileExtensionRepository turWCFileExtensionRepository;
    private final TurWCAttributeMappingRepository turWCAttributeMappingRepository;
    private final TurWCStartingPointRepository turWCStartingPointRepository;
    private final TurWCPluginProcess turWCPluginProcess;

    public TurWCSourceApi(TurWCSourceRepository turWCSourceRepository,
            TurWCAllowUrlRepository turWCAllowUrlRepository,
            TurWCNotAllowUrlRepository turWCNotAllowUrlRepository,
            TurWCFileExtensionRepository turWCFileExtensionRepository,
            TurWCAttributeMappingRepository turWCAttributeMappingRepository,
            TurWCStartingPointRepository turWCStartingPointRepository,
            TurWCPluginProcess turWCPluginProcess) {
        this.turWCSourceRepository = turWCSourceRepository;
        this.turWCAllowUrlRepository = turWCAllowUrlRepository;
        this.turWCNotAllowUrlRepository = turWCNotAllowUrlRepository;
        this.turWCFileExtensionRepository = turWCFileExtensionRepository;
        this.turWCAttributeMappingRepository = turWCAttributeMappingRepository;
        this.turWCStartingPointRepository = turWCStartingPointRepository;
        this.turWCPluginProcess = turWCPluginProcess;
    }

    @GetMapping
    public List<TurIntegrationWcSourceDTO> list() {
        return turWCSourceRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @GetMapping("/structure")
    public TurIntegrationWcSourceDTO structure() {
        return new TurIntegrationWcSourceDTO();
    }

    @GetMapping("/{id}")
    public TurIntegrationWcSourceDTO get(@PathVariable String id) {
        return turWCSourceRepository.findById(id).map(source -> {
            TurIntegrationWcSourceDTO dto = toDto(source);
            turWCAllowUrlRepository.findByTurWCSource(source).ifPresent(list -> dto.allowUrls = list.stream()
                    .map(u -> new TurIntegrationWcUrlDTO(u.getId(), u.getUrl())).toList());
            turWCNotAllowUrlRepository.findByTurWCSource(source).ifPresent(list -> dto.notAllowUrls = list.stream()
                    .map(u -> new TurIntegrationWcUrlDTO(u.getId(), u.getUrl())).toList());
            turWCFileExtensionRepository.findByTurWCSource(source).ifPresent(list -> dto.notAllowExtensions = list
                    .stream().map(e -> new TurIntegrationWcExtensionDTO(e.getId(), e.getExtension())).toList());
            turWCAttributeMappingRepository.findByTurWCSource(source)
                    .ifPresent(list -> dto.attributeMappings = list.stream().map(
                            a -> new TurIntegrationWcAttribDTO(a.getId(), a.getName(), a.getClassName(), a.getText()))
                            .toList());
            turWCStartingPointRepository.findByTurWCSource(source)
                    .ifPresent(list -> dto.startingPoints = list.stream()
                            .map(sp -> new TurIntegrationWcUrlDTO(sp.getId(), sp.getUrl())).toList());
            return dto;
        }).orElse(new TurIntegrationWcSourceDTO());
    }

    @PutMapping("/{id}")
    public TurIntegrationWcSourceDTO update(@PathVariable String id, @RequestBody TurIntegrationWcSourceDTO dto) {
        return turWCSourceRepository.findById(id).map(edit -> {
            edit.setTitle(dto.title);
            edit.setDescription(dto.description);
            edit.setLocale(dto.locale != null ? Locale.forLanguageTag(dto.locale) : null);
            edit.setLocaleClass(dto.localeClass);
            edit.setUrl(dto.url);
            edit.setUsername(dto.username);
            edit.setPassword(dto.password);
            edit.setTurSNSites(singletonSites(dto.turSNSite));

            edit.setAllowUrls(toAllowUrls(edit, dto.allowUrls));
            edit.setNotAllowUrls(toNotAllowUrls(edit, dto.notAllowUrls));
            edit.setNotAllowExtensions(toExtensions(edit, dto.notAllowExtensions));
            edit.setAttributeMappings(toAttribs(edit, dto.attributeMappings));
            edit.setStartingPoints(toStartingPoints(edit, dto.startingPoints));

            turWCSourceRepository.save(edit);
            return toDto(edit);
        }).orElse(new TurIntegrationWcSourceDTO());
    }

    @Transactional
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable String id) {
        return turWCSourceRepository.findById(id).map(source -> {
            turWCSourceRepository.delete(source);
            return true;
        }).orElse(false);
    }

    @PostMapping
    public TurIntegrationWcSourceDTO add(@RequestBody TurIntegrationWcSourceDTO dto) {
        TurWCSource source = new TurWCSource();
        source.setTitle(dto.title);
        source.setDescription(dto.description);
        source.setLocale(dto.locale != null ? Locale.forLanguageTag(dto.locale) : null);
        source.setLocaleClass(dto.localeClass);
        source.setUrl(dto.url);
        source.setUsername(dto.username);
        source.setPassword(dto.password);
        source.setTurSNSites(singletonSites(dto.turSNSite));
        source.setAllowUrls(toAllowUrls(source, dto.allowUrls));
        source.setNotAllowUrls(toNotAllowUrls(source, dto.notAllowUrls));
        source.setNotAllowExtensions(toExtensions(source, dto.notAllowExtensions));
        source.setAttributeMappings(toAttribs(source, dto.attributeMappings));
        source.setStartingPoints(toStartingPoints(source, dto.startingPoints));
        turWCSourceRepository.save(source);
        return toDto(source);
    }

    @GetMapping("{id}/crawl")
    public ResponseEntity<Object> crawl(@PathVariable String id) {
        return turWCSourceRepository.findById(id).map(source -> {
            turWCPluginProcess.start(source);
            return ResponseEntity.ok().build();
        }).orElse(ResponseEntity.notFound().build());
    }

    private TurIntegrationWcSourceDTO toDto(TurWCSource source) {
        TurIntegrationWcSourceDTO dto = new TurIntegrationWcSourceDTO();
        dto.id = source.getId();
        dto.title = source.getTitle();
        dto.description = source.getDescription();
        dto.locale = source.getLocale() != null ? source.getLocale().toLanguageTag() : null;
        dto.localeClass = source.getLocaleClass();
        dto.url = source.getUrl();
        dto.username = source.getUsername();
        dto.password = source.getPassword();
        dto.turSNSite = source.getTurSNSites().stream().findFirst().orElse(null);
        dto.allowUrls = Collections.emptyList();
        dto.notAllowUrls = Collections.emptyList();
        dto.notAllowExtensions = Collections.emptyList();
        dto.attributeMappings = Collections.emptyList();
        dto.startingPoints = Collections.emptyList();
        return dto;
    }

    private static Collection<String> singletonSites(String site) {
        if (site == null)
            return new HashSet<>();
        return new HashSet<>(Collections.singletonList(site));
    }

    private static Collection<TurWCAllowUrl> toAllowUrls(TurWCSource parent, List<TurIntegrationWcUrlDTO> urls) {
        if (urls == null)
            return new HashSet<>();
        return urls.stream().map(u -> {
            TurWCAllowUrl e = new TurWCAllowUrl();
            e.setId(u.id);
            e.setUrl(u.url);
            e.setTurWCSource(parent);
            return e;
        }).collect(Collectors.toSet());
    }

    private static Collection<TurWCNotAllowUrl> toNotAllowUrls(TurWCSource parent, List<TurIntegrationWcUrlDTO> urls) {
        if (urls == null)
            return new HashSet<>();
        return urls.stream().map(u -> {
            TurWCNotAllowUrl e = new TurWCNotAllowUrl();
            e.setId(u.id);
            e.setUrl(u.url);
            e.setTurWCSource(parent);
            return e;
        }).collect(Collectors.toSet());
    }

    private static Collection<TurWCFileExtension> toExtensions(TurWCSource parent,
            List<TurIntegrationWcExtensionDTO> exts) {
        if (exts == null)
            return new HashSet<>();
        return exts.stream().map(x -> {
            TurWCFileExtension e = new TurWCFileExtension();
            e.setId(x.id);
            e.setExtension(x.extension);
            e.setTurWCSource(parent);
            return e;
        }).collect(Collectors.toSet());
    }

    private static Collection<TurWCAttributeMapping> toAttribs(TurWCSource parent,
            List<TurIntegrationWcAttribDTO> attribs) {
        if (attribs == null)
            return new HashSet<>();
        return attribs.stream().map(a -> {
            TurWCAttributeMapping e = new TurWCAttributeMapping();
            e.setId(a.id);
            e.setName(a.name);
            e.setClassName(a.className);
            e.setText(a.text);
            e.setTurWCSource(parent);
            return e;
        }).collect(Collectors.toSet());
    }

    private static Collection<TurWCStartingPoint> toStartingPoints(TurWCSource parent,
            List<TurIntegrationWcUrlDTO> urls) {
        if (urls == null)
            return new HashSet<>();
        return urls.stream().map(u -> {
            TurWCStartingPoint e = new TurWCStartingPoint();
            e.setId(u.id);
            e.setUrl(u.url);
            e.setTurWCSource(parent);
            return e;
        }).collect(Collectors.toSet());
    }

    public static class TurIntegrationWcSourceDTO {
        public String id;
        public String title;
        public String description;
        public String locale;
        public String localeClass;
        public String url;
        public String turSNSite;
        public String username;
        public String password;
        public List<TurIntegrationWcUrlDTO> allowUrls;
        public List<TurIntegrationWcUrlDTO> notAllowUrls;
        public List<TurIntegrationWcExtensionDTO> notAllowExtensions;
        public List<TurIntegrationWcAttribDTO> attributeMappings;
        public List<TurIntegrationWcUrlDTO> startingPoints;
    }

    public static record TurIntegrationWcUrlDTO(String id, String url) {
    }

    public static record TurIntegrationWcExtensionDTO(String id, String extension) {
    }

    public static record TurIntegrationWcAttribDTO(String id, String name, String className, String text) {
    }
}
