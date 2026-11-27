package com.forza.crm.common;

import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PageableFactory {
    public Pageable create(int page, int size, String sort, String direction, Set<String> allowed) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100.");
        if (!allowed.contains(sort)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field.");
        Sort.Direction parsed;
        try { parsed = Sort.Direction.fromString(direction); }
        catch (IllegalArgumentException exception) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort direction must be asc or desc."); }
        return PageRequest.of(page, size, Sort.by(parsed, sort));
    }
}
