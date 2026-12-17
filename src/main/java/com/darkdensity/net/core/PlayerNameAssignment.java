package com.darkdensity.net.core;

import java.io.Serializable;

/** Assigned unique lobby name; equal to the requested name when available. */
public class PlayerNameAssignment implements Serializable {
	private static final long serialVersionUID = 1L;

	private final String name;

	public PlayerNameAssignment(String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}
}
