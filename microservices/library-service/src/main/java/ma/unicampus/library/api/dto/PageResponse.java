package ma.unicampus.library.api.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Même forme que la pagination de l'API du cœur : items, page, size, total. */
public record PageResponse<T>(List<T> items, int page, int size, long total) {

    public static <T> PageResponse<T> de(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
