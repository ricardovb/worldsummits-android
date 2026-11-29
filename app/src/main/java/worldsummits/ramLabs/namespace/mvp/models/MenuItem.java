package worldsummits.ramLabs.namespace.mvp.models;

public class MenuItem {

    private final String title;
    private final Object object;

    public MenuItem(String title, Object object) {
        this.title = title;
        this.object = object;
    }

    public String getTitle() {
        return title;
    }

    public Object getObject() {
        return object;
    }
}
