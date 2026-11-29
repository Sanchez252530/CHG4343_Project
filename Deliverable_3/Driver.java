package Deliverable_3;

import java.util.Scanner;
import java.text.DecimalFormat;

public class Driver {
    public static void main(String[] args){
        Scanner scan = new Scanner (System.in);
        DecimalFormat df = new DecimalFormat("0.000");

        double densityProcess = 1040; // kg/m3
        double dynViscosityProcess = 0.00164; // Pa s
        double specHeatCapProcess = 3600; // J/kg K
        double thermCondProcess = 0.44; // W / mK
        double foulResProcess = 0.0002; // m2K/W

        double processInletTemp = 25; // °C
        double processFlowRate = 2.5; // kg/s

        Fluid processFluid = new Fluid(densityProcess, dynViscosityProcess, specHeatCapProcess, thermCondProcess, foulResProcess, processInletTemp, processFlowRate);

        double densityWater = 975; // kg/m3
        double dynViscosityWater = 0.00038; // Pa s
        double specHeatCapWater = 4200; // J/kg K
        double thermCondWater = 0.66; // W / mK
        double foulResWater = 0.0001; // m2K/W

        double waterInletTemp = 90; // °C
        double waterFlowRate = 2; // kg/s

        Fluid hotWater = new Fluid(densityWater, dynViscosityWater, specHeatCapWater, thermCondWater, foulResWater, waterInletTemp, waterFlowRate);

        double legLength = 6; //m
        double pipeWallCond = 45; // W / mK
        double absRoughness = 0.000045; // m
        double dOuterInside = 0.102; // m
        double wallThickness=0.0035; //m
        int noOfHairpins = 3;

        //Removed for optimization for now but will be assigned values when running the loop
        //boolean isCounterCurrent = true;
        //double dInnerOutside = 0.060; // m
        //double dInnerInside = 0.053; // m

        //Variables, assignments and methods when using NLE
        double targetTemp = 55.0;
        double startBound = 0.5;
        double endBound = 8.0;
        double searchIncrement = 0.01;
        double tolerance = 0.000001;
        int maxIterations = 100;
        int totalCandidates=0;
        //int successCandidates=0;


        //ECONOMIC PARAMETERS
        double pumpEff = 0.7;
        double annOperatingTime = 8000; // h/yr
        double annualizationFactor = 0.18;
        double elecPrice = 0.12; // CAD/kWh
        double installedCostPerModule = 11000; // CAD

        System.out.println("Candidate           Inner Diameter          Outer Diameter          Arrangement         Water side          Flow            Total cost          >Tolerance");
        for (int i=30;i<=90;i+=5){
            double dInnerInside = i/1000.0;
            double dInnerOutside=dInnerInside+2*wallThickness;

            boolean[] flowArrangements={false, true};
            boolean[] waterPlacement={false, true};

            for(int j=0;j<flowArrangements.length;j++){
                boolean isCounterCurrent=flowArrangements[j];
                String arrangement;
                if(isCounterCurrent) {
                    arrangement="Countercurrent";
                } else{
                    arrangement="Parallel";
                }
                for (int k=0;k<waterPlacement.length;k++) {
                    totalCandidates++;
                    boolean waterInInnerPipe = waterPlacement[k];
                    String waterSide;
                    if (waterInInnerPipe) {
                        waterSide = "Inner pipe";
                    } else {
                        waterSide = "Annulus";
                    }
                    Fluid innerFluid;
                    Fluid annulusFluid;

                    if (waterInInnerPipe) {
                        innerFluid = hotWater;
                        annulusFluid = processFluid;
                    } else {
                        innerFluid = processFluid;
                        annulusFluid = hotWater;
                    }
                    try {
                        HeatExchanger HEX = new HeatExchanger(innerFluid, annulusFluid, legLength, pipeWallCond, absRoughness, dOuterInside, dInnerOutside, dInnerInside, noOfHairpins, isCounterCurrent);
                        HeatExchangerResidual residual = new HeatExchangerResidual(HEX, waterInInnerPipe, targetTemp);
                        double requiredWaterFlow = NLESolver.solve(residual, startBound, endBound, searchIncrement, tolerance, maxIterations);
                        HeatExchangerClient Client = residual.clientHEX(requiredWaterFlow);

                        Fluid finalProcessFluid;
                        Fluid finalHotWater;

                        if (waterInInnerPipe) {

                            finalProcessFluid = Client.getHEX().getAnnulusFluid();
                            finalHotWater = Client.getHEX().getInnerFluid();

                        } else {

                            finalProcessFluid = Client.getHEX().getInnerFluid();
                            finalHotWater = Client.getHEX().getAnnulusFluid();
                        }

                        double processOutletTemp = Client.outletTemp(finalProcessFluid);
                        double hotWaterOutletTemp = Client.outletTemp(finalHotWater);
                        double finalResidual = processOutletTemp - targetTemp;

                        String isGreaterThanTolerance;
                        if (Math.abs(finalResidual) > tolerance) {
                            isGreaterThanTolerance = "True";
                        } else {
                            isGreaterThanTolerance = "False";
                        }

                        double heatTransferRate = Client.heatTransferRate();
                        double innerReynolds = Client.innerRe();
                        double annulusReynolds = Client.annulusRe();
                        double innerPressureDrop = Client.innerPressureDrop();
                        double annulusPressureDrop = Client.annulusPressureDrop();

                        CostCenter Costing = new CostCenter(Client, pumpEff, annOperatingTime, annualizationFactor, elecPrice, installedCostPerModule);
                        double hotWaterPumpingCost;
                        double processPumpingCost;

                        if (waterInInnerPipe) {
                            hotWaterPumpingCost = Costing.innerPumpingCost();
                            processPumpingCost = Costing.annulusPumpingCost();
                        } else {
                            hotWaterPumpingCost = Costing.annulusPumpingCost();
                            processPumpingCost = Costing.innerPumpingCost();
                        }
                        double annualizedCapitalCost = Costing.annualizedCapCost();
                        double totalAnnualCost = Costing.HEXCost();
                        System.out.println(totalCandidates+"                         " + df.format(dInnerInside)+"                  " + df.format(dInnerOutside) +"            "+ arrangement+"              " + waterSide+"            " + df.format(requiredWaterFlow) +"            " + df.format(totalAnnualCost) + "              "+ isGreaterThanTolerance);
                    } catch (RootFinderException e){
                        if (e.isIterationLimitReached()){
                            System.out.println(totalCandidates + ": Maximum iterations reached");
                        } else {
                            System.out.println(totalCandidates + ": No root found");
                        }
                    } catch (IllegalArgumentException e){
                        System.out.println(totalCandidates + ": Invalid engineering conditions");
                        System.out.println(e.getMessage());
                    }
                }
            }
        }

        System.out.println(totalCandidates);

        //System.out.println("Temperature residual: " + df.format(residual) + " C");
        //System.out.println("Required hot water flow rate: " + requiredWaterFlow + " kg/s");
        //System.out.println("Heat transfer rate is "+df.format(Client.heatTransferRate())+" W");
        //System.out.println("Hot water outlet temp is "+df.format(Client.outletTemp(Client.getHEX().getAnnulusFluid()))+" C");
        //System.out.println("Process fluid outlet temp is "+df.format(Client.outletTemp(Client.getHEX().getInnerFluid()))+" C");
        //System.out.println("");
        //System.out.println("Hot water pumping cost is "+df.format(Costing.annulusPumpingCost())+" CAD/year");
        //System.out.println("Process pumping cost is "+df.format(Costing.innerPumpingCost())+" CAD/year");
        //System.out.println("Annualized cost is "+df.format(Costing.annualizedCapCost())+" CAD/year");
        //System.out.println("");
        //System.out.println("Total cost is "+df.format(Costing.HEXCost())+" CAD/year");
    }
}
