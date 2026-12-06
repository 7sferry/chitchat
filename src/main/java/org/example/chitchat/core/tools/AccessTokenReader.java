package org.example.chitchat.core.tools;

import org.example.chitchat.domain.session.AccessGrant;

import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface AccessTokenReader{
	Optional<AccessGrant> read(String token);
}
