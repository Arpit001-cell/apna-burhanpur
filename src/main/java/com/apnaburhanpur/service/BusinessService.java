package com.apnaburhanpur.service;

import com.apnaburhanpur.dto.BusinessRequest;
import com.apnaburhanpur.dto.BusinessResponse;
import com.apnaburhanpur.dto.PhotoResponse;
import com.apnaburhanpur.entity.Area;
import com.apnaburhanpur.entity.Business;
import com.apnaburhanpur.entity.BusinessPhoto;
import com.apnaburhanpur.entity.BusinessStatus;
import com.apnaburhanpur.entity.Category;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.exception.ResourceNotFoundException;
import com.apnaburhanpur.repository.AppUserRepository;
import com.apnaburhanpur.repository.AreaRepository;
import com.apnaburhanpur.repository.BusinessRepository;
import com.apnaburhanpur.repository.CategoryRepository;
import com.apnaburhanpur.util.SlugUtil;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class BusinessService {

    private static final Pattern PHONE = Pattern.compile("^[6-9]\\d{9}$");
    private static final int MAX_PHOTOS = 5;

    private final BusinessRepository businessRepository;
    private final AreaRepository areaRepository;
    private final CategoryRepository categoryRepository;
    private final AppUserRepository userRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public BusinessResponse create(Long ownerId, BusinessRequest req) {
        Business b = Business.builder().build();
        b.setOwner(userRepository.getReferenceById(ownerId));
        apply(b, req);
        b.setSlug(uniqueSlug(b.getCity().getId(), b.getName()));
        return toResponse(businessRepository.save(b));
    }

    @Transactional(readOnly = true)
    public List<BusinessResponse> listMine(Long ownerId) {
        return businessRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BusinessResponse getMine(Long ownerId, Long id) {
        return toResponse(findMine(ownerId, id));
    }

    /** Edit ke baad listing dobara PENDING ho jati hai, taaki admin phir se check kare. */
    @Transactional
    public BusinessResponse update(Long ownerId, Long id, BusinessRequest req) {
        Business b = findMine(ownerId, id);
        Long oldCityId = b.getCity().getId();
        apply(b, req);
        if (!oldCityId.equals(b.getCity().getId())) {
            b.setSlug(uniqueSlug(b.getCity().getId(), b.getName()));
        }
        b.setStatus(BusinessStatus.PENDING);
        b.setRejectReason(null);
        return toResponse(businessRepository.save(b));
    }

    @Transactional
    public BusinessResponse addPhoto(Long ownerId, Long id, MultipartFile file) {
        Business b = findMine(ownerId, id);
        if (b.getPhotos().size() >= MAX_PHOTOS) {
            throw bad("Ek business ki 5 se zyada photos nahi ho sakti");
        }
        String url = fileStorageService.saveImage(file);
        b.getPhotos().add(BusinessPhoto.builder()
                .business(b).url(url).sortOrder(b.getPhotos().size()).build());
        return toResponse(businessRepository.save(b));
    }

    @Transactional
    public BusinessResponse deletePhoto(Long ownerId, Long id, Long photoId) {
        Business b = findMine(ownerId, id);
        BusinessPhoto photo = b.getPhotos().stream()
                .filter(p -> p.getId().equals(photoId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Photo nahi mili"));
        b.getPhotos().remove(photo);
        fileStorageService.delete(photo.getUrl());
        int i = 0;
        for (BusinessPhoto p : b.getPhotos()) {
            p.setSortOrder(i++);
        }
        return toResponse(businessRepository.save(b));
    }

    // ---------- andar ke helpers ----------

    /** Sirf apni business milti hai. Dusre ki ho to "nahi mili" (404), taaki pata na chale ki wo hai. */
    private Business findMine(Long ownerId, Long id) {
        return businessRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Business nahi mili"));
    }

    private void apply(Business b, BusinessRequest req) {
        String name = oneLine(req.name(), 120);
        String description = trimmed(req.description(), 2000);
        String phone = digits(req.phone());
        String whatsapp = digits(req.whatsapp());

        if (name.length() < 2) {
            throw bad("Business ka naam likhein");
        }
        if (description.length() < 15) {
            throw bad("Kam se kam 15 akshar ka description likhein");
        }
        if (!PHONE.matcher(phone).matches()) {
            throw bad("Sahi 10 digit ka mobile number likhein");
        }
        if (!whatsapp.isEmpty() && !PHONE.matcher(whatsapp).matches()) {
            throw bad("Sahi 10 digit ka WhatsApp number likhein");
        }
        if (req.areaId() == null) {
            throw bad("Area chunein");
        }

        Area area = areaRepository.findById(req.areaId()).orElseThrow(() -> bad("Area sahi nahi hai"));
        if (!area.getCity().isActive()) {
            throw bad("Ye sheher abhi available nahi hai");
        }

        Category category = null;
        String custom = null;
        if (req.categoryId() != null) {
            category = categoryRepository.findById(req.categoryId()).filter(Category::isActive)
                    .orElseThrow(() -> bad("Category sahi nahi hai"));
        } else {
            custom = oneLine(req.customCategory(), 80);
            if (custom.isEmpty()) {
                throw bad("Category chunein, ya Other mein apni category likhein");
            }
        }

        b.setArea(area);
        b.setCity(area.getCity());
        b.setCategory(category);
        b.setCustomCategory(custom);
        b.setName(name);
        b.setDescription(description);
        b.setPhone(phone);
        b.setWhatsapp(whatsapp.isEmpty() ? null : whatsapp);
        b.setAddress(emptyToNull(oneLine(req.address(), 255)));
        b.setTiming(emptyToNull(oneLine(req.timing(), 100)));
    }

    private String uniqueSlug(Long cityId, String name) {
        String base = SlugUtil.toSlug(name);
        String slug = base;
        int n = 2;
        while (businessRepository.existsByCityIdAndSlug(cityId, slug)) {
            slug = base + "-" + n++;
        }
        return slug;
    }

    public  BusinessResponse toResponse(Business b) {
        Category c = b.getCategory();
        return new BusinessResponse(
                b.getId(), b.getName(), b.getSlug(), b.getDescription(), b.getPhone(),
                b.getWhatsapp(), b.getAddress(), b.getTiming(),
                b.getCity().getName(), b.getArea().getId(), b.getArea().getName(),
                c == null ? null : c.getId(), c == null ? null : c.getName(), b.getCustomCategory(),
                b.getStatus().name(), b.getRejectReason(), b.isFeatured(), b.isVerified(),
                b.getPhotos().stream().map(p -> new PhotoResponse(p.getId(), p.getUrl())).toList(),
                b.getCreatedAt());
    }

    private static String oneLine(String s, int max) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    private static String trimmed(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    /** "+91 98765 43210" jaisa likha ho to bhi 10 digit nikal leta hai. */
    private static String digits(String s) {
        if (s == null) return "";
        String d = s.replaceAll("\\D", "");
        return (d.length() == 12 && d.startsWith("91")) ? d.substring(2) : d;
    }

    private static String emptyToNull(String s) {
        return s.isEmpty() ? null : s;
    }

    private ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, msg);
    }
}