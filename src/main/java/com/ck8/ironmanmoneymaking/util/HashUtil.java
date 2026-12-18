package com.ck8.ironmanmoneymaking.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Computes SHA-256 hex digests for verifying declarative catalog integrity.
 */
public final class HashUtil
{
	private HashUtil()
	{
	}

	public static String sha256Hex(String content)
	{
		if (content == null)
		{
			return "";
		}
		return sha256Hex(content.getBytes(StandardCharsets.UTF_8));
	}

	public static String sha256Hex(byte[] bytes)
	{
		try
		{
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] digest = md.digest(bytes);
			StringBuilder sb = new StringBuilder(digest.length * 2);
			for (byte b : digest)
			{
				sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
				sb.append(Character.forDigit(b & 0xF, 16));
			}
			return sb.toString();
		}
		catch (NoSuchAlgorithmException e)
		{
			throw new IllegalStateException("SHA-256 unavailable", e);
		}
	}
}
