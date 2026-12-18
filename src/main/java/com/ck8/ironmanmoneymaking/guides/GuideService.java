package com.ck8.ironmanmoneymaking.guides;

import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Manages interactive per-method preparation & manual execution checklists,
 * persisting checked steps locally per character.
 */
@Singleton
public class GuideService
{
	private final LocalStorageService storageService;

	@Inject
	public GuideService(LocalStorageService storageService)
	{
		this.storageService = storageService;
	}

	public boolean isStepChecked(String methodId, String stepKey)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data == null || methodId == null || stepKey == null)
		{
			return false;
		}
		Set<String> set = data.getGuideCheckedSteps().get(methodId);
		return set != null && set.contains(stepKey);
	}

	public void setStepChecked(String methodId, String stepKey, boolean checked)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data == null || methodId == null || stepKey == null)
		{
			return;
		}
		Set<String> set = data.getGuideCheckedSteps().computeIfAbsent(methodId, k -> new HashSet<>());
		if (checked)
		{
			set.add(stepKey);
		}
		else
		{
			set.remove(stepKey);
		}
		storageService.saveActiveProfile();
	}

	public boolean isOneTimeCompleted(String methodId)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		return data != null && data.getCompletedOneTimeMethodIds().contains(methodId);
	}

	public void setOneTimeCompleted(String methodId, boolean completed)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data == null || methodId == null)
		{
			return;
		}
		if (completed)
		{
			data.getCompletedOneTimeMethodIds().add(methodId);
		}
		else
		{
			data.getCompletedOneTimeMethodIds().remove(methodId);
		}
		storageService.saveActiveProfile();
	}

	public boolean isFavorite(String methodId)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		return data != null && data.getFavoriteMethodIds().contains(methodId);
	}

	public void toggleFavorite(String methodId)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data == null || methodId == null)
		{
			return;
		}
		if (!data.getFavoriteMethodIds().add(methodId))
		{
			data.getFavoriteMethodIds().remove(methodId);
		}
		storageService.saveActiveProfile();
	}

	public void recordRecentMethod(MoneyMakingMethod method)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data == null || method == null)
		{
			return;
		}
		data.getRecentMethodIds().remove(method.getId());
		data.getRecentMethodIds().add(0, method.getId());
		while (data.getRecentMethodIds().size() > 8)
		{
			data.getRecentMethodIds().remove(data.getRecentMethodIds().size() - 1);
		}
		storageService.saveActiveProfile();
	}
}
