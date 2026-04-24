// scripts/grant-roles.js
import { ethers } from "ethers";
import { createRequire } from "module";
import {
    RPC_URL,
    CONTRACT_ADDRESS,
    PRIVATE_KEY,
    WITHERING_ADDRESS,
    ROLLING_ADDRESS,
    WRAPPING_HEAPING_ADDRESS,
    PARTIAL_OXIDATION_ADDRESS,
    OXIDATION_ADDRESS,
    FERMENTATION_ADDRESS,
    DRYING_ADDRESS,
    ROASTING_ADDRESS,
    AGING_ADDRESS,
    PRESSING_ADDRESS,
    PACKING_ADDRESS,
} from "../src/config/env.js";

const require = createRequire(import.meta.url);
const rawJson = require("../abi/TeaTraceability.json");
const ABI = Array.isArray(rawJson) ? rawJson : rawJson.abi;

async function main() {
    const provider = new ethers.JsonRpcProvider(RPC_URL);
    const ownerWallet = new ethers.Wallet(PRIVATE_KEY, provider); // harus owner kontrak
    const contract = new ethers.Contract(CONTRACT_ADDRESS, ABI, ownerWallet);

    console.log("Owner on-chain:", await contract.owner());
    console.log("Sender (PRIVATE_KEY):", ownerWallet.address);

    // Grant role Withering
    if (WITHERING_ADDRESS) {
        const txW = await contract.grantRole(WITHERING_ADDRESS, "Withering");
        console.log("grantRole Withering tx.hash:", txW.hash);
        await txW.wait();
        console.log("Withering granted.");
    } else {
        console.warn("WITHERING_ADDRESS belum di-set di .env");
    }

    // Grant role Rolling
    if (ROLLING_ADDRESS) {
        const txR = await contract.grantRole(ROLLING_ADDRESS, "Rolling");
        console.log("grantRole Rolling tx.hash:", txR.hash);
        await txR.wait();
        console.log("Rolling granted.");
    } else {
        console.warn("ROLLING_ADDRESS belum di-set di .env");
    }

    // Grant role WrappingHeaping
    if (WRAPPING_HEAPING_ADDRESS) {
        const txWH = await contract.grantRole(WRAPPING_HEAPING_ADDRESS, "Wrapping/Heaping");
        console.log("grantRole Wrapping/Heaping tx.hash:", txWH.hash);
        await txWH.wait();
        console.log("Wrapping/Heaping granted.");
    } else {
        console.warn("WRAPPING_HEAPING_ADDRESS belum di-set di .env");
    }

    // Grant role PartialOxidation
    if (PARTIAL_OXIDATION_ADDRESS) {
        const txPO = await contract.grantRole(PARTIAL_OXIDATION_ADDRESS, "Partial oxidation");
        console.log("grantRole Partial oxidation tx.hash:", txPO.hash);
        await txPO.wait();
        console.log("PartialOxidation granted.");
    } else {
        console.warn("PARTIAL_OXIDATION_ADDRESS belum di-set di .env");
    }

    // Grant role Oxidation
    if (OXIDATION_ADDRESS) {
        const txOx = await contract.grantRole(OXIDATION_ADDRESS, "Oxidation");
        console.log("grantRole Oxidation tx.hash:", txOx.hash);
        await txOx.wait();
        console.log("Oxidation granted.");
    } else {
        console.warn("OXIDATION_ADDRESS belum di-set di .env");
    }

    // Grant role Fermentation
    if (FERMENTATION_ADDRESS) {
        const txF = await contract.grantRole(FERMENTATION_ADDRESS, "Fermentation");
        console.log("grantRole Fermentation tx.hash:", txF.hash);
        await txF.wait();
        console.log("Fermentation granted.");
    } else {
        console.warn("FERMENTATION_ADDRESS belum di-set di .env");
    }

    // Grant role Drying
    if (DRYING_ADDRESS) {
        const txD = await contract.grantRole(DRYING_ADDRESS, "Drying");
        console.log("grantRole Drying tx.hash:", txD.hash);
        await txD.wait();
        console.log("Drying granted.");
    } else {
        console.warn("DRYING_ADDRESS belum di-set di .env");
    }

    // Grant role Roasting
    if (ROASTING_ADDRESS) {
        const txRo = await contract.grantRole(ROASTING_ADDRESS, "Roasting");
        console.log("grantRole Roasting tx.hash:", txRo.hash);
        await txRo.wait();
        console.log("Roasting granted.");
    } else {
        console.warn("ROASTING_ADDRESS belum di-set di .env");
    }

    // Grant role Aging
    if (AGING_ADDRESS) {
        const txA = await contract.grantRole(AGING_ADDRESS, "Aging");
        console.log("grantRole Aging tx.hash:", txA.hash);
        await txA.wait();
        console.log("Aging granted.");
    } else {
        console.warn("AGING_ADDRESS belum di-set di .env");
    }

    // Grant role Pressing
    if (PRESSING_ADDRESS) {
        const txPr = await contract.grantRole(PRESSING_ADDRESS, "Pressing");
        console.log("grantRole Pressing tx.hash:", txPr.hash);
        await txPr.wait();
        console.log("Pressing granted.");
    } else {
        console.warn("PRESSING_ADDRESS belum di-set di .env");
    }

    // Grant role Packing
    if (PACKING_ADDRESS) {
        const txPa = await contract.grantRole(PACKING_ADDRESS, "Packing");
        console.log("grantRole Packing tx.hash:", txPa.hash);
        await txPa.wait();
        console.log("Packing granted.");
    } else {
        console.warn("PACKING_ADDRESS belum di-set di .env");
    }

    console.log("Selesai grant roles.");
}
main().catch(console.error);
