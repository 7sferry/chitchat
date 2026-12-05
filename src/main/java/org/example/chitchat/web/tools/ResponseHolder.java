package org.example.chitchat.web.tools;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public class ResponseHolder<T>{
	private T value;

	public void set(T value){
		this.value = value;
	}

	public T get(){
		return value;
	}
}
