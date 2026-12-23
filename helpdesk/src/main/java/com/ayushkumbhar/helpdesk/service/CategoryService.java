package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.dto.CategoryResponse;
import com.ayushkumbhar.helpdesk.dto.CreateCategoryRequest;
import com.ayushkumbhar.helpdesk.dto.UpdateCategoryRequest;
import com.ayushkumbhar.helpdesk.entity.Category;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.repository.CategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> findActive() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    /** Hidden categories included, for the admin page. */
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    public CategoryResponse findById(Long id) {
        return CategoryResponse.from(getCategory(id));
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        String name = request.name().strip();
        if (categoryRepository.existsByName(name)) {
            throw nameTaken(name);
        }
        Category category = new Category(name, request.description().strip());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, UpdateCategoryRequest request) {
        Category category = getCategory(id);
        if (request.name() != null) {
            String name = request.name().strip();
            if (categoryRepository.existsByNameAndIdNot(name, id)) {
                throw nameTaken(name);
            }
            category.rename(name);
        }
        if (request.description() != null) {
            category.describe(request.description().strip());
        }
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return CategoryResponse.from(category);
    }

    private Category getCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private static ConflictException nameTaken(String name) {
        return new ConflictException("Category " + name + " already exists");
    }
}
