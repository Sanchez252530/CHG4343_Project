package Deliverable_3;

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

    public HeatExchangerClient clientHEX(double x){

        if (x < 0.5 || x > 8.0) throw new IllegalArgumentException("Hot water flow rate outside allowed range");

        HeatExchanger tempHEX = new HeatExchanger(this.HEX);

        if (hotWaterInInnerPipe){
            Fluid hotWater = tempHEX.getInnerFluid();
            hotWater.setFlowRate(x);
            tempHEX.setInnerFluid(hotWater);
        } else {
            Fluid hotWater = tempHEX.getAnnulusFluid();
            hotWater.setFlowRate(x);
            tempHEX.setAnnulusFluid(hotWater);
        }
        return new HeatExchangerClient(tempHEX);
    }

    @Override
    public double evaluate(double x){
        HeatExchangerClient client = clientHEX(x);
        Fluid processFluid;
        if (hotWaterInInnerPipe){
            processFluid = client.getHEX().getAnnulusFluid();
        } else {
            processFluid = client.getHEX().getInnerFluid();
        }
        double processOutletTemp = client.outletTemp(processFluid);
        return processOutletTemp - this.targetTemp;
    }
}
