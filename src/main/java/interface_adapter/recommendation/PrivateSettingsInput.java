package interface_adapter.recommendation;

import use_case.edit_profile.EditProfileInputData;
import use_case.edit_profile.EditProfileOutputData;

/** Self-editable settings from the profile form. Verification is assigned separately. */
public final class PrivateSettingsInput {
    private final String utorid;
    private final boolean shareContactInfo;
    private final EditProfileOutputData loadedProfile;

    /**
     * Captures the entered identifier and contact visibility.
     * @param utorid optional self-reported identifier
     * @param shareContactInfo whether peers may see the contact handle
     */
    public PrivateSettingsInput(String utorid, boolean shareContactInfo) {
        this(utorid, shareContactInfo, null);
    }

    PrivateSettingsInput(String utorid, boolean shareContactInfo, EditProfileOutputData loadedProfile) {
        this.utorid = utorid;
        this.shareContactInfo = shareContactInfo;
        this.loadedProfile = loadedProfile;
    }

    EditProfileInputData applyTo(EditProfileInputData edits) {
        final EditProfileInputData result;
        if (loadedProfile == null) {
            result = edits.withPrivateSettings(utorid, shareContactInfo);
        }
        else {
            result = edits.withPrivateSettings(utorid, shareContactInfo, loadedProfile);
        }
        return result;
    }

    public String getUtorid() {
        return utorid;
    }

    public boolean isShareContactInfo() {
        return shareContactInfo;
    }
}
