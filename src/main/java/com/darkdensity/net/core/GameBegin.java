package com.darkdensity.net.core;

import java.io.Serializable;

/**
 * Sentinel sent by the server once its world finished loading. Clients start
 * their simulation when they receive it, or immediately after loading if it
 * already arrived.
 */
public class GameBegin implements Serializable {
	private static final long serialVersionUID = 1L;
}
