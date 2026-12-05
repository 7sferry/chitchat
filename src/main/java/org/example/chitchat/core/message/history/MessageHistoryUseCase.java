package org.example.chitchat.core.message.history;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface MessageHistoryUseCase{
	void execute(MessageHistoryRequest request, MessageHistoryPresenter presenter);
}
