package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.dto.AiModelCreateDto;
import com.lhs.helperchange.dto.AiModelUpdateDto;
import com.lhs.helperchange.dto.AiModelVo;
import com.lhs.helperchange.entity.AiModel;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.AiModelMapper;
import com.lhs.helperchange.util.ApiKeyCipherService;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiModelService {

    private final AiModelMapper aiModelMapper;
    private final ApiKeyCipherService apiKeyCipherService;

    public List<AiModelVo> listAll() {
        return aiModelMapper.selectListByQuery(
                        QueryWrapper.create().orderBy("sort_order", true).orderBy("id", true))
                .stream()
                .map(this::toVo)
                .toList();
    }

    public AiModel getById(Long id) {
        AiModel model = aiModelMapper.selectOneById(id);
        if (model == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR.getCode(), "模型不存在");
        }
        return model;
    }

    @Transactional
    public AiModelVo create(AiModelCreateDto dto) {
        String cipher = apiKeyCipherService.encrypt(dto.getApiKey());
        String mask = apiKeyCipherService.mask(dto.getApiKey());
        AiModel model = AiModel.builder()
                .label(dto.getLabel().trim())
                .providerId(dto.getProviderId())
                .model(dto.getModel().trim())
                .baseUrl(dto.getBaseUrl().trim())
                .apiKeyCipher(cipher)
                .apiKeyMask(mask)
                .contextWindow(dto.getContextWindow())
                .sortOrder(nextSortOrder())
                .build();
        aiModelMapper.insert(model);
        return toVo(model);
    }

    @Transactional
    public AiModelVo update(Long id, AiModelUpdateDto dto) {
        AiModel model = getById(id);
        if (dto.getLabel() != null && !dto.getLabel().isBlank()) {
            model.setLabel(dto.getLabel().trim());
        }
        if (dto.getProviderId() != null) {
            model.setProviderId(dto.getProviderId());
        }
        if (dto.getModel() != null && !dto.getModel().isBlank()) {
            model.setModel(dto.getModel().trim());
        }
        if (dto.getBaseUrl() != null && !dto.getBaseUrl().isBlank()) {
            model.setBaseUrl(dto.getBaseUrl().trim());
        }
        if (dto.getContextWindow() != null) {
            model.setContextWindow(dto.getContextWindow());
        }
        if (dto.getApiKey() != null && !dto.getApiKey().isBlank()) {
            model.setApiKeyCipher(apiKeyCipherService.encrypt(dto.getApiKey()));
            model.setApiKeyMask(apiKeyCipherService.mask(dto.getApiKey()));
        }
        aiModelMapper.update(model);
        return toVo(model);
    }

    @Transactional
    public void delete(Long id) {
        if (aiModelMapper.deleteById(id) == 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR.getCode(), "模型不存在");
        }
    }

    public String decryptApiKey(AiModel model) {
        return apiKeyCipherService.decrypt(model.getApiKeyCipher());
    }

    private int nextSortOrder() {
        AiModel last = aiModelMapper.selectOneByQuery(
                QueryWrapper.create().orderBy("sort_order", false).limit(1));
        return last == null || last.getSortOrder() == null ? 0 : last.getSortOrder() + 1;
    }

    private AiModelVo toVo(AiModel model) {
        AiModelVo vo = new AiModelVo();
        vo.setId(model.getId());
        vo.setLabel(model.getLabel());
        vo.setProviderId(model.getProviderId());
        vo.setModel(model.getModel());
        vo.setBaseUrl(model.getBaseUrl());
        vo.setContextWindow(model.getContextWindow());
        vo.setSortOrder(model.getSortOrder());
        vo.setApiKeyMask(model.getApiKeyMask());
        vo.setHasApiKey(model.getApiKeyCipher() != null && !model.getApiKeyCipher().isBlank());
        return vo;
    }
}
