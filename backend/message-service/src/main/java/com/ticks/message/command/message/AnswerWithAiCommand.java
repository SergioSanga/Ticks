package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.AnswerWithAiInput;
import com.ticks.message.dto.response.AiAnswerResponseDto;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.service.AiAnswerService;
import org.springframework.stereotype.Service;

@Service
public class AnswerWithAiCommand extends CommandExecutor<AnswerWithAiInput, AiAnswerResponseDto> {

    private static final int MIN_QUESTION_LENGTH = 2;
    private static final int MAX_QUESTION_LENGTH = 500;
    private static final int MAX_CONTEXT_MESSAGES = 12;

    private final AiAnswerService aiAnswerService;

    public AnswerWithAiCommand(AiAnswerService aiAnswerService) {
        this.aiAnswerService = aiAnswerService;
    }

    @Override
    protected void preExecute(AnswerWithAiInput input) {
        String question = input.question() == null ? "" : input.question().trim();
        if (question.length() < MIN_QUESTION_LENGTH || question.length() > MAX_QUESTION_LENGTH) {
            throw new BadRequestException("error.ai.answerInvalidQuestion");
        }
        if (input.messageIds() == null || input.messageIds().isEmpty()) {
            throw new BadRequestException("error.ai.answerNoMessages");
        }
    }

    @Override
    protected AiAnswerResponseDto onExecute(AnswerWithAiInput input) {
        return aiAnswerService.answer(
            input.workspaceId(),
            input.userId(),
            input.question().trim(),
            input.messageIds().stream().distinct().limit(MAX_CONTEXT_MESSAGES).toList(),
            input.authors()
        );
    }
}
