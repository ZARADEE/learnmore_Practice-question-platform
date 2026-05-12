package com.quiz.question.service;

import com.quiz.question.dto.*;
import com.quiz.question.entity.Question;
import com.quiz.question.entity.QuestionOption;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.springframework.stereotype.Component;
import java.util.List;

@Mapper(componentModel = "spring")
@Component
public interface QuestionMapper {

    QuestionDTO toDTO(Question question);

    Question toEntity(CreateQuestionRequest request);

    void updateEntityFromDTO(UpdateQuestionRequest request, @MappingTarget Question question);

    OptionDTO toDTO(QuestionOption option);

    QuestionOption toEntity(OptionRequest request);

    OptionDTO optionRequestToDTO(OptionRequest request);

    default List<OptionDTO> toDTOListFromRequest(List<OptionRequest> requests) {
        if (requests == null) {
            return null;
        }
        return requests.stream()
                .map(this::optionRequestToDTO)
                .toList();
    }

    default List<QuestionOption> toEntityOptions(List<OptionRequest> requests) {
        if (requests == null) {
            return null;
        }
        return requests.stream()
                .map(this::toEntity)
                .toList();
    }
}

