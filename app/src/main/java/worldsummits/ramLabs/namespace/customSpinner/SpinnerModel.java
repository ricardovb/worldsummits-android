package worldsummits.ramLabs.namespace.customSpinner;

public class SpinnerModel {

    private String Name = "";
    private String Image = "";
    private String Desc = "";

    /***********
     * Set Methods
     ******************/
    public void setName(String Name) {
        this.Name = Name;
    }

    public void setImage(String Image) {
        this.Image = Image;
    }

    public void setDesc(String Desc) {
        this.Desc = Desc;
    }

    /***********
     * Get Methods
     ****************/
    public String getName() {
        return this.Name;
    }

    public String getImage() {
        return this.Image;
    }

    public String getDesc() {
        return this.Desc;
    }
}