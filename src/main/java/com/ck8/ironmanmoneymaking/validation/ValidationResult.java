package com.ck8.ironmanmoneymaking.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Value;

@Value
public class ValidationResult
{
	boolean valid;
	List<String> errors;
	List<String> warnings;

	public static ValidationResult ok(List<String> warnings)
	{
		return new ValidationResult(true, Collections.emptyList(),
			warnings != null ? Collections.unmodifiableList(new ArrayList<>(warnings)) : Collections.emptyList());
	}

	public static ValidationResult fail(List<String> errors, List<String> warnings)
	{
		return new ValidationResult(false,
			errors != null ? Collections.unmodifiableList(new ArrayList<>(errors)) : Collections.emptyList(),
			warnings != null ? Collections.unmodifiableList(new ArrayList<>(warnings)) : Collections.emptyList());
	}
}
