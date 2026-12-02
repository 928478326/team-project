package use_case.social_profile;

/** Applies questionnaire validation and visibility at the public profile boundary. */
public final class ProfileInteractor implements ProfileInputBoundary {
    private final ProfileDataAccessInterface store;

    public ProfileInteractor(ProfileDataAccessInterface store) {
        this.store = store;
    }

    @Override
    public ProfileForm edit(String owner) {
        return store.read(owner);
    }

    @Override
    public void save(String owner, ProfileForm original, ProfileForm answers) {
        answers.validate();
        if (!store.writeIfUnchanged(owner, original, answers)) {
            throw new IllegalStateException("Your matching profile changed. Reload saved answers and try again.");
        }
    }

    @Override
    public ProfileCard introduction(String target) {
        final ProfileForm form = store.read(target);
        if (!form.isMatching() || form.getPhotos().isEmpty()) {
            throw new IllegalArgumentException("This introduction is no longer available.");
        }
        return new ProfileCard(target, store.displayName(target), form);
    }

    @Override
    public ProfileCard open(String viewer, String target) {
        final ProfileForm form = store.read(target);
        if (!viewer.equals(target) && !ProfileForm.PUBLIC.equals(form.getVisibility())
                && !ProfileForm.MATCH.equals(form.getVisibility())) {
            throw new IllegalArgumentException("This profile is private.");
        }
        return new ProfileCard(target, store.displayName(target), form);
    }
}
