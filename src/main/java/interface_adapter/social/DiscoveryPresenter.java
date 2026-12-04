package interface_adapter.social;

import java.util.List;

import interface_adapter.ViewModel;
import use_case.discover_people.DiscoveryOutputBoundary;

/** Publishes the entry result as an observable, session-local deck. */
public final class DiscoveryPresenter extends ViewModel<List<String>> implements DiscoveryOutputBoundary {
    public DiscoveryPresenter() {
        super("introductions");
        setState(List.of());
    }

    @Override
    public void present(List<String> peers) {
        setState(List.copyOf(peers));
        firePropertyChanged();
    }
}
