/*-
 * SPDX-License-Identifier: BSD-2-Clause
 *
 * Copyright (c) 2012, Apps4Av Inc. (apps4av.com)
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 * 1. Redistributions of source code must retain the above copyright
 *    notice unmodified, this list of conditions, and the following
 *    disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in the
 *    documentation and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE AUTHOR ``AS IS'' AND ANY EXPRESS OR
 * IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES
 * OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR ANY DIRECT, INDIRECT,
 * INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF
 * THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.ds.avare.cap;

//import static com.ds.avare.StorageService.mPref;

import java.util.LinkedList;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Paint.Style;

import com.ds.avare.StorageService;
import com.ds.avare.gps.GpsParams;
import com.ds.avare.instruments.DistanceRings;
import com.ds.avare.position.Origin;
import com.ds.avare.position.Scale;
import com.ds.avare.storage.Preferences;
import com.ds.avare.utils.Helper;
//import com.ds.avare.sar.SARPattern;

/**
 * The class that draws cap grid lines, and labels grids
 * 
 * @author zkhan, postalservice14
 *
 */
public class DrawCapLines {

    private Paint mPaint;
	private LinkedList<Chart> mCharts;
	private Chart mRecentChart;
	

    /*
     * Setup paint and styles to draw
     */
	public DrawCapLines(float textSize) {
    	mPaint = new Paint();
    	mPaint.setTextSize(textSize);
        mPaint.setStyle(Style.FILL);
        mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);
    	mPaint.setAntiAlias(true);
    	
    	// Get charts from static list
    	mCharts = CapChartFetcher.getInstance().getCharts();
    	// Get the first chart in the cache
    	mRecentChart = mCharts.getFirst();
	}

	/*
	 * Draw the cap lines in the view area that are separated at CapChartFetcher.GRID_SIZE intervals on lat/lon
	 * Then find and draw labels of the grid segments thus formed
	 */
	// added gpsParams to begin to build SAR patterns inside CAP Grids.

	public void draw(Canvas canvas, Origin origin, Scale scale, GpsParams gpsParams) {
		// Get SAR pattern center from preferences (or use current GPS)
		// Get SAR pattern center from preferences
		//Preferences pref = StorageService.getInstance().getPreferences();
		double patternLat = StorageService.getInstance().getPreferences().getSARPatternCenterLat();
		double patternLon = StorageService.getInstance().getPreferences().getSARPatternCenterLon();

		// If not set (0.0), use current GPS position
		if (patternLat == 0.0 && gpsParams != null) {
			patternLat = gpsParams.getLatitude();
			patternLon = gpsParams.getLongitude();
		}
		// If still 0.0 (no GPS), use hardcoded fallback
		if (patternLat == 0.0) {
			patternLat = 37.2569;
			patternLon = -115.7438;
}
			/*
		 * 
		 * For speed, draw no more than 16 grid sections 4x4 (2x2 X 2x2)
		 *
		 */
		double latitudeCenter = origin.getLatitudeCenter();
		double longitudeCenter = origin.getLongitudeCenter();
				
		double latitudeUpper = snapToGrid(latitudeCenter + CapChartFetcher.GRID_SIZE * 2);
		double latitudeLower = snapToGrid(latitudeCenter - CapChartFetcher.GRID_SIZE * 2);
		double longitudeLeft = snapToGrid(longitudeCenter - CapChartFetcher.GRID_SIZE * 2);
		double longitudeRight = snapToGrid(longitudeCenter + CapChartFetcher.GRID_SIZE * 2);

		// blue line
    	mPaint.setColor(Color.BLUE);

		// draw horizontal lines along latitude in increments of CapChartFetcher.GRID_SIZE
		int x0 = (int)origin.getOffsetX(longitudeLeft);
		int x1 = (int)origin.getOffsetX(longitudeRight);
		for(double lat = latitudeUpper; lat >= latitudeLower; lat -= CapChartFetcher.GRID_SIZE) {
			int y = (int)origin.getOffsetY(lat); 
			canvas.drawLine(x0, y , x1, y, mPaint);
		}

		// draw vertical lines along longitude in increments of CapChartFetcher.GRID_SIZE
		int y0 = (int)origin.getOffsetY(latitudeUpper);
		int y1 = (int)origin.getOffsetY(latitudeLower);
		for(double lon = longitudeLeft; lon <= longitudeRight; lon += CapChartFetcher.GRID_SIZE) {
			int x = (int)origin.getOffsetX(lon); 
			canvas.drawLine(x, y0 , x, y1, mPaint);
		}
		// RED SAR Grid line

// Get the selected SAR pattern type from preferences
		String selectedPattern = StorageService.getInstance().getPreferences().getSARPattern();
        double SARLegLen = StorageService.getInstance().getPreferences().getSARPatternLegLength();
        double SARLegSep = StorageService.getInstance().getPreferences().getSARPatternSepLimit();
        double SARLegCount = StorageService.getInstance().getPreferences().getSARPatternLegCount();
        double SARLegInitHdg = StorageService.getInstance().getPreferences().getSARPatternInitHdg();
        String SARFirstTurn = StorageService.getInstance().getPreferences().getSARPattern1stTurn();


// Only draw SAR pattern if one is selected (not "None")
 	float xoff = (float) (origin.getOffsetX(-115.8583));
	float yoff = (float) (origin.getOffsetY(37.2833));
    int sarscale = (int)(origin.getPixelsInNmAtLatitude(1, 37.2333));

		if (!selectedPattern.equals("None")) {
			// Common setup for all patterns
			 xoff = (float) (origin.getOffsetX(patternLon));
			 yoff = (float) (origin.getOffsetY(patternLat));
			 sarscale = (int) (origin.getPixelsInNmAtLatitude(1, patternLat));

		}

			// these (below)

		// changing from hard coded test values


		//int sarscale = (int)(origin.getPixelsInNmAtLatitude(1, patternLat));

		// removing hard code prototype
		if (selectedPattern.equals("Grid")) {
			int passes = (int) SARLegCount;
			int gridSARleg = (int) SARLegLen;
            int gridSARsep = (int) (SARLegSep);
            int gridTurn = 1;
            if ("Left".equals(SARFirstTurn)){gridTurn = 1;
            }
            else {
                gridTurn = -1;
            }
            double gridangle = Math.toRadians((double) (90.0-SARLegInitHdg));
			mPaint.setStyle(Style.STROKE);
			mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
			mPaint.setColor(Color.YELLOW);

			canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
			canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
			mPaint.setColor(Color.BLACK);
			canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
			canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);
// if flight plan is not active, paint the pattern for the pilot to see.
			mPaint.setColor(Color.RED);
			for (int nopasses = 0; nopasses < passes; nopasses += 2) {
				//canvas.drawLine(xoff + nopasses * sarscale, yoff, xoff + nopasses * sarscale, yoff + gridSARleg * sarscale, mPaint);
                canvas.drawLine(xoff , yoff,  xoff + (float) Math.cos(gridangle)*gridSARleg*sarscale , yoff - (float) Math.sin(gridangle)*gridSARleg*sarscale, mPaint);
                xoff = xoff + (float) Math.cos(gridangle)*gridSARleg*sarscale;
                yoff = yoff - (float) Math.sin(gridangle)*gridSARleg*sarscale;
                mPaint.setColor(Color.BLUE);
				if (nopasses + 1 < passes)
					canvas.drawLine(xoff , yoff , xoff + (float) Math.cos(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale, yoff - (float) Math.sin(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale, mPaint);
                xoff = xoff + (float) Math.cos(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale;
                yoff = yoff - (float) Math.sin(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale;
				mPaint.setColor(Color.RED);
				if (nopasses + 1 < passes)
					canvas.drawLine(xoff , yoff , xoff + (float) Math.cos(gridangle+Math.PI)*gridSARleg*sarscale, yoff - (float) Math.sin(gridangle+Math.PI)*gridSARleg*sarscale, mPaint);
				xoff = xoff + (float) Math.cos(gridangle+Math.PI)*gridSARleg*sarscale;
                yoff = yoff - (float) Math.sin(gridangle+Math.PI)*gridSARleg*sarscale;
                mPaint.setColor(Color.BLUE);
				if (nopasses + 2 < passes)
					canvas.drawLine(xoff , yoff, xoff + (float) Math.cos(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale, yoff- (float) Math.sin(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale, mPaint);
				xoff = xoff + (float) Math.cos(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale;
                yoff = yoff - (float) Math.sin(gridangle+gridTurn*Math.PI/2)*gridSARsep*sarscale;
                mPaint.setColor(Color.RED);
			}
		}
		if (selectedPattern.equals("Sector 6")) {
			// put in SAR 6 leg sector search here
			// take out original area search
			mPaint.setStyle(Style.FILL);
			mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);


			int sar6leg = 2;


			mPaint.setStyle(Style.STROKE);
			mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
			mPaint.setColor(Color.YELLOW);

			canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
			canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
			mPaint.setColor(Color.BLACK);
			canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
			canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);

			mPaint.setColor(Color.RED);

			canvas.drawLine(xoff, yoff - sar6leg * sarscale, xoff, yoff + sar6leg * sarscale, mPaint);
			mPaint.setColor(Color.BLUE);
			canvas.drawLine(xoff, yoff + sar6leg * sarscale, (float) (xoff + sar6leg * 0.866 * sarscale), (float) (yoff + sar6leg * 0.5 * sarscale), mPaint);
			mPaint.setColor(Color.RED);
			canvas.drawLine((float) (xoff + sar6leg * 0.866 * sarscale), (float) (yoff + sar6leg * 0.5 * sarscale), (float) (xoff - sar6leg * 0.866 * sarscale), (float) (yoff - sar6leg * 0.5 * sarscale), mPaint);
			mPaint.setColor(Color.BLUE);
			canvas.drawLine((float) (xoff - sar6leg * 0.866 * sarscale), (float) (yoff - sar6leg * 0.5 * sarscale), (float) (xoff - sar6leg * 0.866 * sarscale), (float) (yoff + sar6leg * 0.5 * sarscale), mPaint);
			mPaint.setColor(Color.RED);
			canvas.drawLine((float) (xoff - sar6leg * 0.866 * sarscale), (float) (yoff + sar6leg * 0.5 * sarscale), (float) (xoff + sar6leg * 0.866 * sarscale), (float) (yoff - sar6leg * 0.5 * sarscale), mPaint);
		}

        if (selectedPattern.equals("Sector 8")) {
            // put in SAR 8 leg sector search here
            // take out original area search
            mPaint.setStyle(Style.FILL);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);


            int sar8leg = 4;

            mPaint.setStyle(Style.STROKE);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
            mPaint.setColor(Color.YELLOW);

            canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
            canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
            mPaint.setColor(Color.BLACK);
            canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
            canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);

            mPaint.setColor(Color.RED);

            canvas.drawLine(xoff, yoff - sar8leg * sarscale, xoff, yoff + sar8leg * sarscale, mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine(xoff, yoff + sar8leg * sarscale, (float) (xoff + sar8leg * 0.707 * sarscale), (float) (yoff + sar8leg * 0.707 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar8leg * 0.707 * sarscale), (float) (yoff + sar8leg * 0.707 * sarscale), (float) (xoff - sar8leg * 0.707 * sarscale), (float) (yoff - sar8leg * 0.707 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar8leg * 0.707 * sarscale), (float) (yoff - sar8leg * 0.707 * sarscale), (float) (xoff - sar8leg * sarscale), (float) (yoff), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff -sar8leg * sarscale), (float) (yoff), (float) (xoff + sar8leg * sarscale), (float) (yoff), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff + sar8leg * sarscale), (float) (yoff), (float) (xoff + sar8leg * 0.707 * sarscale), (float) (yoff - sar8leg * 0.707 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff+ sar8leg * 0.707 * sarscale), (float) (yoff - sar8leg * 0.707 * sarscale), (float) (xoff - sar8leg * 0.707 * sarscale), (float) (yoff + sar8leg * 0.707 * sarscale), mPaint);
        }
        if (selectedPattern.equals("Sector 10")) {
            // put in SAR 10 leg sector search here
            // take out original area search
            mPaint.setStyle(Style.FILL);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);


            int sar10leg = 5;

            mPaint.setStyle(Style.STROKE);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
            mPaint.setColor(Color.YELLOW);

            canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
            canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
            mPaint.setColor(Color.BLACK);
            canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
            canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);

            mPaint.setColor(Color.RED);
            canvas.drawLine(xoff, yoff - sar10leg * sarscale, xoff, yoff + sar10leg * sarscale, mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine(xoff, yoff + sar10leg * sarscale, (float) (xoff + sar10leg * 0.588 * sarscale), (float) (yoff + sar10leg * 0.809 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar10leg * 0.588 * sarscale), (float) (yoff + sar10leg * 0.809 * sarscale), (float) (xoff - sar10leg * 0.588 * sarscale), (float) (yoff - sar10leg * 0.809 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar10leg * 0.588 * sarscale), (float) (yoff - sar10leg * 0.809 * sarscale), (float) (xoff - sar10leg * 0.951 * sarscale), (float) (yoff - sar10leg * 0.309 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar10leg * 0.951 * sarscale), (float) (yoff - sar10leg * 0.309 * sarscale), (float) (xoff + sar10leg * 0.951 * sarscale), (float) (yoff + sar10leg * 0.309 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff + sar10leg * 0.951 * sarscale), (float) (yoff + sar10leg * 0.309 * sarscale), (float) (xoff + sar10leg * 0.951 * sarscale), (float) (yoff - sar10leg * 0.309 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff+ sar10leg * 0.951 * sarscale), (float) (yoff - sar10leg * 0.309 * sarscale), (float) (xoff - sar10leg * 0.951 * sarscale), (float) (yoff + sar10leg * 0.309 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar10leg * 0.951 * sarscale), (float) (yoff + sar10leg * 0.309 * sarscale), (float) (xoff - sar10leg * 0.588 * sarscale), (float) (yoff + sar10leg * 0.809 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar10leg * 0.588 * sarscale), (float) (yoff + sar10leg * 0.809 * sarscale), (float) (xoff + sar10leg * 0.588 * sarscale), (float) (yoff - sar10leg * 0.809 * sarscale), mPaint);
        }
        if (selectedPattern.equals("Sector 12")) {
            // put in SAR 12 leg sector search here
            // take out original area search
            mPaint.setStyle(Style.FILL);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);


            int sar12leg = 6;

            mPaint.setStyle(Style.STROKE);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
            mPaint.setColor(Color.YELLOW);

            canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
            canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
            mPaint.setColor(Color.BLACK);
            canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
            canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);

            mPaint.setColor(Color.RED);
            canvas.drawLine(xoff, yoff - sar12leg * sarscale, xoff, yoff + sar12leg * sarscale, mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine(xoff, yoff + sar12leg * sarscale, (float) (xoff + sar12leg * 0.5 * sarscale), (float) (yoff + sar12leg * 0.866 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar12leg * 0.5 * sarscale), (float) (yoff + sar12leg * 0.866 * sarscale), (float) (xoff - sar12leg * 0.5 * sarscale), (float) (yoff - sar12leg * 0.866 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar12leg * 0.5 * sarscale), (float) (yoff - sar12leg * 0.866 * sarscale), (float) (xoff - sar12leg * 0.866 * sarscale), (float) (yoff - sar12leg * 0.5 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar12leg * 0.866 * sarscale), (float) (yoff - sar12leg * 0.5 * sarscale), (float) (xoff + sar12leg * 0.866 * sarscale), (float) (yoff + sar12leg * 0.5 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff + sar12leg * 0.866 * sarscale), (float) (yoff + sar12leg * 0.5 * sarscale), (float) (xoff + sar12leg * sarscale), (float) (yoff), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar12leg * sarscale), (float) (yoff), (float) (xoff - sar12leg * sarscale), (float) (yoff), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar12leg * sarscale), (float) (yoff), (float) (xoff - sar12leg * 0.866 * sarscale), (float) (yoff + sar12leg * 0.5 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar12leg * 0.866 * sarscale), (float) (yoff + sar12leg * 0.5 * sarscale), (float) (xoff + sar12leg * 0.866 * sarscale), (float) (yoff - sar12leg * 0.5 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff + sar12leg * 0.866 * sarscale), (float) (yoff - sar12leg * 0.5 * sarscale), (float) (xoff + sar12leg * 0.5 * sarscale), (float) (yoff - sar12leg * 0.866 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar12leg * 0.5 * sarscale), (float) (yoff - sar12leg * 0.866 * sarscale), (float) (xoff - sar12leg * 0.5 * sarscale), (float) (yoff + sar12leg * 0.866 * sarscale), mPaint);
        }
		// put in SAR 14 leg sector search here
        if (selectedPattern.equals("Sector 14")) {
            mPaint.setStyle(Style.FILL);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);


            int sar14leg = 9;

            mPaint.setStyle(Style.STROKE);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
            mPaint.setColor(Color.YELLOW);

            canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
            canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
            mPaint.setColor(Color.BLACK);
            canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
            canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);

            mPaint.setColor(Color.RED);
            canvas.drawLine(xoff, yoff + sar14leg * sarscale, xoff, yoff - sar14leg * sarscale, mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine(xoff, yoff - sar14leg * sarscale, (float) (xoff + sar14leg * 0.434 * sarscale), (float) (yoff - sar14leg * 0.901 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar14leg * 0.434 * sarscale), (float) (yoff - sar14leg * 0.901 * sarscale), (float) (xoff - sar14leg * 0.434 * sarscale), (float) (yoff + sar14leg * 0.901 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar14leg * 0.434 * sarscale), (float) (yoff + sar14leg * 0.901 * sarscale), (float) (xoff - sar14leg * 0.782 * sarscale), (float) (yoff + sar14leg * 0.623 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar14leg * 0.782 * sarscale), (float) (yoff + sar14leg * 0.623 * sarscale), (float) (xoff + sar14leg * 0.782 * sarscale), (float) (yoff - sar14leg * 0.623 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff + sar14leg * 0.782 * sarscale), (float) (yoff - sar14leg * 0.623 * sarscale), (float) (xoff + sar14leg * 0.975 * sarscale), (float) (yoff - sar14leg * 0.223 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar14leg * 0.975 * sarscale), (float) (yoff - sar14leg * 0.223 * sarscale), (float) (xoff - sar14leg * 0.975 * sarscale), (float) (yoff + sar14leg * 0.223 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar14leg * 0.975 * sarscale), (float) (yoff + sar14leg * 0.223 * sarscale), (float) (xoff - sar14leg * 0.975 * sarscale), (float) (yoff - sar14leg * 0.223 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar14leg * 0.975 * sarscale), (float) (yoff - sar14leg * 0.223 * sarscale), (float) (xoff + sar14leg * 0.975 * sarscale), (float) (yoff + sar14leg * 0.223 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff + sar14leg * 0.975 * sarscale), (float) (yoff + sar14leg * 0.223 * sarscale), (float) (xoff + sar14leg * 0.712 * sarscale), (float) (yoff + sar14leg * 0.623 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff + sar14leg * 0.712 * sarscale), (float) (yoff + sar14leg * 0.623 * sarscale), (float) (xoff - sar14leg * 0.712 * sarscale), (float) (yoff - sar14leg * 0.623 * sarscale), mPaint);
            mPaint.setColor(Color.BLUE);
            canvas.drawLine((float) (xoff - sar14leg * 0.712 * sarscale), (float) (yoff - sar14leg * 0.623 * sarscale), (float) (xoff - sar14leg * 0.434 * sarscale), (float) (yoff - sar14leg * 0.901 * sarscale), mPaint);
            mPaint.setColor(Color.RED);
            canvas.drawLine((float) (xoff - sar14leg * 0.434 * sarscale), (float) (yoff - sar14leg * 0.901 * sarscale), (float) (xoff + sar14leg * 0.434 * sarscale), (float) (yoff + sar14leg * 0.901 * sarscale), mPaint);

        }

        if (selectedPattern.equals("Expanding Square")) {
// put in SAR Expanding square search here

            mPaint.setStyle(Style.FILL);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);


            int expandSARleg = 1;

            mPaint.setStyle(Style.STROKE);
            mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 4);
            mPaint.setColor(Color.YELLOW);

            canvas.drawCircle(xoff, yoff, sarscale / 4, mPaint);
            canvas.drawCircle(xoff, yoff, sarscale / 2, mPaint);
            mPaint.setColor(Color.BLACK);
            canvas.drawCircle(xoff, yoff, 3 * sarscale / 8, mPaint);
            canvas.drawCircle(xoff, yoff, 5 * sarscale / 8, mPaint);

            mPaint.setColor(Color.RED);

            canvas.drawLine(xoff, yoff, xoff, yoff + expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff, yoff + expandSARleg * sarscale, xoff + expandSARleg * sarscale, yoff + expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + expandSARleg * sarscale, yoff + expandSARleg * sarscale, xoff + expandSARleg * sarscale, yoff - expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + expandSARleg * sarscale, yoff - expandSARleg * sarscale, xoff - expandSARleg * sarscale, yoff - expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff - expandSARleg * sarscale, yoff - expandSARleg * sarscale, xoff - expandSARleg * sarscale, yoff + 2 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff - expandSARleg * sarscale, yoff + 2 * expandSARleg * sarscale, xoff + 2 * expandSARleg * sarscale, yoff + 2 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + 2 * expandSARleg * sarscale, yoff + 2 * expandSARleg * sarscale, xoff + 2 * expandSARleg * sarscale, yoff - 2 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + 2 * expandSARleg * sarscale, yoff - 2 * expandSARleg * sarscale, xoff - 2 * expandSARleg * sarscale, yoff - 2 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff - 2 * expandSARleg * sarscale, yoff - 2 * expandSARleg * sarscale, xoff - 2 * expandSARleg * sarscale, yoff + 3 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff - 2 * expandSARleg * sarscale, yoff + 3 * expandSARleg * sarscale, xoff + 3 * expandSARleg * sarscale, yoff + 3 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + 3 * expandSARleg * sarscale, yoff + 3 * expandSARleg * sarscale, xoff + 3 * expandSARleg * sarscale, yoff - 3 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + 3 * expandSARleg * sarscale, yoff - 3 * expandSARleg * sarscale, xoff - 3 * expandSARleg * sarscale, yoff - 3 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff - 3 * expandSARleg * sarscale, yoff - 3 * expandSARleg * sarscale, xoff - 3 * expandSARleg * sarscale, yoff + 4 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff - 3 * expandSARleg * sarscale, yoff + 4 * expandSARleg * sarscale, xoff + 4 * expandSARleg * sarscale, yoff + 4 * expandSARleg * sarscale, mPaint);
            canvas.drawLine(xoff + 4 * expandSARleg * sarscale, yoff + 4 * expandSARleg * sarscale, xoff + 4 * expandSARleg * sarscale, yoff - 4 * expandSARleg * sarscale, mPaint);
        }
		mPaint.setStyle(Style.FILL);
		mPaint.setStrokeWidth(Helper.getDpiToPix(StorageService.getInstance().getApplicationContext()) * 2);



		// draw vertical lines along longitude in increments of CapChartFetcher.GRID_SIZE
	//	int y2 = (int)origin.getOffsetY(latitudeUpper);
	//	int y3 = (int)origin.getOffsetY(latitudeLower);
	//	for(double lon = longitudeLeft; lon <= longitudeRight; lon += CapChartFetcher.GRID_SIZE) {
	//		int x = (int)origin.getOffsetX(lon);
	//		canvas.drawLine(x/16, y2/16 , x/16, y2/16, mPaint);
	//	}

		// text color
        mPaint.setColor(Color.WHITE);

		// Now draw names of grids
		for(double lat = latitudeUpper; lat > latitudeLower; lat -= CapChartFetcher.GRID_SIZE) {
			for(double lon = longitudeLeft; lon < longitudeRight; lon += CapChartFetcher.GRID_SIZE) {
				/*
				 * Draw grid segment names
				 */
		        StorageService.getInstance().getShadowedText().draw(canvas, mPaint, getGridName(lat, lon), Color.BLACK,
		        		(int)origin.getOffsetX(lon + CapChartFetcher.GRID_SIZE / 2), 
		        		(int)origin.getOffsetY(lat - CapChartFetcher.GRID_SIZE / 2));
			}
		}
	}
	
	/**
	 * Rounding of input to 2 digits decimal of CapChartFetcher.GRID_SIZE
	 * @param in
	 * @return
	 */
	private double snapToGrid(double in) {
		// round to closest CapChartFetcher.GRID_SIZE
		double out = (double)Math.round(in / CapChartFetcher.GRID_SIZE) * CapChartFetcher.GRID_SIZE;
		return (double)Math.round(out * 100) / 100;
	}

	/**
	 * Get the name of CAP grid from the latitude and longitude of top left of the grid segment
	 * @param latitude
	 * @param longitude
	 * @return
	 */
	private String getGridName(double latitude, double longitude) {
		
		// Graphics rect increases values in x,y down and to right, but latitude decreases down hence negative sign
		Rect grid = new Rect(
				Chart.makeCapCoordinate(longitude),
				Chart.makeCapCoordinate(-latitude),
				Chart.makeCapCoordinate(longitude + CapChartFetcher.GRID_SIZE),
				Chart.makeCapCoordinate(-(latitude - CapChartFetcher.GRID_SIZE)));
		
		// Intersect with a chart to find this grid's place
		// First find in the most recently found chart, chances are we will find 
		// that it is still intersecting with the recently found chart.
		// Reduces the worst case complexity from 37x16 intersections to  (37 + 36 + 2)x4 i.e. twice as fast.
		// However real savings come when all grids lie on the same LAST chart, then potential saving is 
		// 37x16 to 37 + 15 i.e. 11 times as fast
		String name = getName(mRecentChart, grid);
		if(name != null) {
			return name;
		}
		// Not found in recent, find in all
		for (Chart chart : mCharts) {
			name = getName(chart, grid);
			if(name != null) {
				mRecentChart = chart;
				return name;
			}
		}
		return "";
	}

	/**
	 * Get name of chart if it intersects with the grid
	 * @return
	 */
	private String getName(Chart chart, Rect grid) {
		Rect ch = chart.getRect();
		if(Rect.intersects(grid, ch)) {
			
			/*
			 * Found chart it lies on. Now find the grid name
			 */
			String name = chart.getIdentifier();
			
			/*
			 * Grid name contains index
			 */
			int distx = Math.abs(chart.getRect().left - grid.left);
			int disty = Math.abs(chart.getRect().top - grid.top);

			// This is how many sections in one row of chart
			int xdivs = Math.abs(chart.getRect().left - chart.getRect().right);
			
			// Join index to form the name, index of 1
			return name + (disty * xdivs + distx + 1);
		}
		return null;
	}
	
}
