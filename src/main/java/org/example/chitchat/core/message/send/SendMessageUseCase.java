package org.example.chitchat.core.message.send;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface SendMessageUseCase{
	void execute(SendMessageRequest request, SendMessagePresenter presenter);
}
