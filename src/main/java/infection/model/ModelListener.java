package infection.model;

public interface ModelListener {
    void onTick(InfectionState state);
    void onEvent(String message);
}