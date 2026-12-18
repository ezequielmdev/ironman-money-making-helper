package com.ck8.ironmanmoneymaking.util;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Enforces HTTPS-only connections to strictly allowlisted public read-only hosts.
 */
public final class DomainGuard
{
	public static final Set<String> ALLOWED_HOSTS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
		"oldschool.runescape.wiki",
		"prices.runescape.wiki",
		"raw.githubusercontent.com",
		"api.github.com"
	)));

	private DomainGuard()
	{
	}

	public static boolean isAllowedHttpsUrl(String url)
	{
		if (url == null || url.trim().isEmpty())
		{
			return false;
		}
		try
		{
			URI uri = URI.create(url.trim());
			if (!"https".equalsIgnoreCase(uri.getScheme()))
			{
				return false;
			}
			String host = uri.getHost();
			if (host == null)
			{
				return false;
			}
			return ALLOWED_HOSTS.contains(host.toLowerCase(Locale.ROOT));
		}
		catch (IllegalArgumentException ex)
		{
			return false;
		}
	}
}
