package Deliverable_3;

//This class connects our existing heat exchanger model to the NLE solver provided by the professor.

public class HeatExchangerResidual implements NLEFunction {


    private HeatExchanger HEX;
    private boolean hotWaterInInnerPipe;
    private double targetTemp;

    public HeatExchangerResidual(HeatExchanger HEX, boolean hotWaterInInnerPipe, double targetTemp){

        if (HEX == null) throw new IllegalArgumentException("Heat exchanger cannot be null");

        this.HEX = new HeatExchanger(HEX);
        this.hotWaterInInnerPipe = hotWaterInInnerPipe;
        this.targetTemp = targetTemp;
    }

    //Creates a heat exchanger client using a trial hot water mass flow rate x.
    // All other design parameters remain unchanged.
    // This method allows us to reuse the existing engineering calculations instead of implementing them again in the residual function.

    public HeatExchangerClient clientHEX(double x){

        if (x < 0.5 || x > 8.0) throw new IllegalArgumentException("Hot water flow rate outside allowed range");

        // Create a new copy for each trial so that
        // previous iterations do not affect the next one.
        HeatExchanger tempHEX = new HeatExchanger(this.HEX);

        // Determine which passage contains the hot water.
        if (hotWaterInInnerPipe){
            Fluid hotWater = tempHEX.getInnerFluid();
            // Update the hot water mass flow rate.
            hotWater.setFlowRate(x);
            tempHEX.setInnerFluid(hotWater);
        } else {
            // Same procedure when the hot water
            // is located in the annulus.
            Fluid hotWater = tempHEX.getAnnulusFluid();
            hotWater.setFlowRate(x);
            tempHEX.setAnnulusFluid(hotWater);
        }
        // Create a client to perform the engineering
        // calculations using the updated flow rate.
        return new HeatExchangerClient(tempHEX);
    }



    @Override
    public double evaluate(double x){
        // Create a heat exchanger client using the
        // current trial hot water mass flow rate.
        HeatExchangerClient client = clientHEX(x);
        Fluid processFluid;

        // Identify the process fluid based on the
        // placement of the hot water.
        if (hotWaterInInnerPipe){
            processFluid = client.getHEX().getAnnulusFluid();
        } else {
            processFluid = client.getHEX().getInnerFluid();
        }
        // Reuse the existing outlet temperature method
        // to calculate the process outlet temperature.
        double processOutletTemp = client.outletTemp(processFluid);


        return processOutletTemp - this.targetTemp;
    }
}
