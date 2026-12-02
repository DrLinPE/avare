/*
Copyright (c) 2012, Apps4Av Inc. (apps4av.com) 
All rights reserved.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:

    * Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.
    *     * Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.
    *
    *     THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
*/

package com.ds.avare.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.ds.avare.R;
import com.ds.avare.gps.GpsParams;
import com.ds.avare.instruments.VNAV;
import com.ds.avare.utils.Helper;
import com.ds.avare.flight.Aircraft;
import com.ds.avare.StorageService;
import com.ds.avare.place.Destination;
/**
 * 
 * @author zkhan
 *
 * Draws memory use 
 */
public class PfdView extends View {

    /*
     * PFD View.
     *
     * Its easier to draw if cartesian coordinates are used in percentage. Use x() and y() functions to draw.
     *
     * All fixed numbers are found through layout percentages.
     *
     */
    private Paint            mPaint;
    private Context          mContext;
    private float            mDpi;
    private float            mPitch;
    private float            mRoll;
    private float            mAoa;
    private float            mInclinometer;
    private Path             mPath;
    private float            mWidth;
    private float            mHeight;
    private float            mSpeed;
    private float            mSpeedChange;
    private float            mAltitude;
    private float            mAltitudeChange;
    private float            mVsi;
    private RectF            mRectf;
    private float            mYaw;
    private float            mTurnTrend;
    private float            mTo;
    private String          mIDnext;
    private double          mDistnext;
    private String          mTimenext;
    private boolean         mGpsInitialized;  // Track whether GPS has provided valid data

    private float            mCdi;
    private float            mVdi;
    private  int             mVs0;
    private  int             mVfe;
    private  int             mVs1;
    private int              mVno;
    private  int             mVne;
    private  int             mVmc;
    private  int             mVyse;


    private static final float SPEED_TEN = 1.5f;
    private static final float ALTITUDE_THOUSAND = 1.5f;
    private static final float VSI_FIVE = 1.5f;
    private static final float PITCH_DEGREE = 4f;
    private static final float VDI_DEGREE = 30f;

    /**
     * PAn the whole drawing up with this fraction of screen to utilize maximum screen
     */
    private static final float Y_PAN = 0.125f;

    /**
     *
     */
    private void setup(Context context) {
        mContext = context;
        mPaint = new Paint();
        mPaint.setAntiAlias(true);
        mPaint.setTypeface(Helper.getTypeFace(mContext));
        mPaint.setTextSize(Helper.adjustTextSize(mContext, R.dimen.pfdTextSize));
        mDpi = Helper.getDpiToPix(context);
        mPitch = 0;
        mSpeed = 80;
        mSpeedChange = 0;
        mAltitude = 20;
        mAltitudeChange = 0;
        mVsi = 0;
        mAoa = 0;
        mYaw = 0;
        mTurnTrend = 0;
        mInclinometer = 0;
        mRoll = 0;
        mCdi = 0;
        mVdi = 3.0f;
        mGpsInitialized = false;  // GPS not initialized at startup
        mIDnext = "";        // Initialize to empty string instead of null
        mTimenext = "--:--"; // Initialize to a default time format
        mDistnext = 0.0;     // Initialize to 0.0 (already default, but explicit is better)

        // need to access non-static data
        // Aircraft acnow = new Aircraft();
        mVs0 = StorageService.getInstance().getAircraft().getVs0();
        mVfe = StorageService.getInstance().getAircraft().getVfe();
        mVs1 = StorageService.getInstance().getAircraft().getVs1();
        mVno = StorageService.getInstance().getAircraft().getVno();
        mVne = StorageService.getInstance().getAircraft().getVne();
        mVmc = StorageService.getInstance().getAircraft().getVmc();
        mVyse = StorageService.getInstance().getAircraft().getVyse();
        mPath = new Path();
    }


    /**
     *
     * @param context
     */
    public PfdView(Context context) {
        super(context);
        setup(context);
    }

    /**
     *
     * @param context
     * @param aset
     */
    public PfdView(Context context, AttributeSet aset) {
        super(context, aset);
        setup(context);
    }

    /**
     * @param context
     * Default for tools, do not call
     */
    public PfdView(Context context, AttributeSet aset, int arg) {
        super(context, aset, arg);
        setup(context);
    }

    /**
     * Xform 0,0 in center, and (100, 100) on top right, and (-100, -100) on bottom left
     * @param yval
     * @return
     */
    private float y(float yval) {
        float yperc = mHeight / 200f;
        return mHeight / 2f - yval * yperc - mHeight * Y_PAN;
    }

    /**
     * Xform 0,0 in center, and (100, 100) on top right, and (-100, -100) on bottom left
     * @param xval
     * @return
     */
    private float x(float xval) {
        float xperc = mWidth / 200f;
        return mWidth / 2f + xval * xperc;
    }


    @Override
    public void onSizeChanged (int w, int h, int oldw, int oldh) {
        mWidth = (float)w;
        mHeight = (float)h;
        if(h < w) {
            return;
        }


        // prealloc rectangles for clip
        mRectf = new RectF(0, 0, 0, 0);

    }

    /* (non-Javadoc)
     * @see android.view.View#onDraw(android.graphics.Canvas)
     */
    @Override
    public void onDraw(Canvas canvas) {
        /*
         * Now draw the target cross hair
         */

        mPaint.setStrokeWidth(2 * mDpi);

        /**
         * Cross on error
         */
        if (mWidth > mHeight) {
            /*
             * SR adding landscape mode
             * SR Attitude, move left, center vertically, enlarge.
             * HSI/CDI move right, center.
             * stop using mHeight * Y_PAN offset since we're now side by side
             *
             *  draw pitch / roll
             */
            canvas.save();

// one by one, change X and Y positions to create landscape layout.


            Paint.Style style = mPaint.getStyle();

            canvas.rotate(mRoll, x(-40), y(0)+mHeight * Y_PAN);
            canvas.translate(0, y(0) - y(mPitch * PITCH_DEGREE));

            mPaint.setColor(Color.BLUE);
            canvas.drawRect(x(-400), y(PITCH_DEGREE * 90), x(400), y(0)+mHeight * Y_PAN, mPaint);

            mPaint.setColor(0xFF826644);
            canvas.drawRect(x(-400), y(0)+mHeight * Y_PAN, x(400), y(-PITCH_DEGREE * 90), mPaint);


            //center attitude degrees
            mPaint.setColor(Color.WHITE);
            canvas.drawLine(x(-150), y(0)+mHeight * Y_PAN, x(150), y(0)+mHeight * Y_PAN, mPaint);

            // degree lines
            float degrees = ((float) Math.round((mPitch + 1.25) / 2.5f) * 2.5f);
            float offset = (mPaint.descent() + mPaint.ascent()) / 2;

            for (float d = -12.5f; d <= 12.5f; d += 2.5) {
                float inc = degrees + d;
                if (0 == inc % 10f) {
                    canvas.drawLine(x(-52), y(inc * PITCH_DEGREE)+mHeight * Y_PAN, x(-28), y(inc * PITCH_DEGREE)+mHeight * Y_PAN, mPaint);
                    if (0 == inc) {
                        continue;
                    }
                    canvas.drawText("  " + Math.round(Math.abs(inc)), x(-28), y(inc * PITCH_DEGREE)+mHeight * Y_PAN - offset, mPaint);
                }
                if (0 == inc % 5f) {
                    canvas.drawLine(x(-44), y(inc * PITCH_DEGREE)+mHeight * Y_PAN, x(-36), y(inc * PITCH_DEGREE)+mHeight * Y_PAN, mPaint);
                } else {
                    canvas.drawLine(x(-42), y(inc * PITCH_DEGREE)+mHeight * Y_PAN, x(-38), y(inc * PITCH_DEGREE)+mHeight * Y_PAN, mPaint);
                }
            }


            canvas.restore();


        /*
         * draw AOA

         SR  removing
         */
        /*
        canvas.save();

        int c1, c2, c3, c4, c5, c6, c7, c8, c9;

        c1 = Color.GRAY;
        c2 = Color.GRAY;
        c3 = Color.GRAY;
        c4 = Color.GRAY;
        c5 = Color.GRAY;
        c6 = Color.GRAY;
        c7 = Color.GRAY;
        c8 = Color.GRAY;
        c9 = Color.GRAY;

        if(mAoa > (1f - 1f/6f)) {
            c9 = Color.RED;
        }
        if(mAoa > (1f - 2f/6f)) {
            c8 = Color.RED;
        }
        if (mAoa > (1f - 2.5f/6f)) {
            c7 = Color.YELLOW;
        }
        if (mAoa > (1f - 3f/6f)) {
            c6 = Color.YELLOW;
        }
        if (mAoa > (1f - 3.5f/6f)) {
            c5 = Color.YELLOW;
        }
        if (mAoa > (1f - 4f/6f)) {
            c4 = Color.YELLOW;
        }
        if (mAoa > (1f - 4.5f/6f)) {
            c3 = Color.GREEN;
        }
        if (mAoa > (1f - 5.0f/6f)) {
            c2 = Color.GREEN;
        }
        if (mAoa >= (0)) {
            c1 = Color.GREEN;
        }

        mPaint.setColor(Color.BLACK);
        mPath.reset();
        mPath.moveTo(x(-45) , y(31));
        mPath.lineTo(x(-45), y(5));
        mPath.lineTo(x(-25), y(5));
        mPath.lineTo(x(-25), y(31));

        canvas.drawPath(mPath, mPaint);

        mPaint.setColor(c1);
        canvas.drawLine(x(-44), y(6), x(-26), y(6), mPaint);

        mPaint.setColor(c2);
        canvas.drawLine(x(-44), y(9), x(-26), y(9), mPaint);

        mPaint.setColor(c3);
        canvas.drawLine(x(-44), y(12), x(-38), y(12), mPaint);
        canvas.drawLine(x(-32), y(12), x(-26), y(12), mPaint);
        canvas.drawCircle(x(-35), y(12), 4, mPaint);

        mPaint.setColor(c4);
        canvas.drawLine(x(-44), y(15), x(-26), y(15), mPaint);

        mPaint.setColor(c5);
        canvas.drawLine(x(-44), y(18), x(-38), y(18), mPaint);
        canvas.drawLine(x(-32), y(18), x(-26), y(18), mPaint);

        //chevrons
        mPaint.setColor(c6);
        canvas.drawLine(x(-44), y(21), x(-35), y(18), mPaint);
        canvas.drawLine(x(-35), y(18), x(-26), y(21), mPaint);

        mPaint.setColor(c7);
        canvas.drawLine(x(-44), y(24), x(-35), y(21), mPaint);
        canvas.drawLine(x(-35), y(21), x(-26), y(24), mPaint);

        mPaint.setColor(c8);
        canvas.drawLine(x(-44), y(27), x(-35), y(24), mPaint);
        canvas.drawLine(x(-35), y(24), x(-26), y(27), mPaint);

        mPaint.setColor(c9);
        canvas.drawLine(x(-44), y(30), x(-35), y(27), mPaint);
        canvas.drawLine(x(-35), y(27), x(-26), y(30), mPaint);

        canvas.restore();
SR  end of commenting out AoA

         */
            canvas.save();

            canvas.rotate(mRoll, x(-40), y(0)+mHeight * Y_PAN);

            //draw roll arc
            mPaint.setColor(Color.WHITE);
            mPaint.setStyle(Paint.Style.STROKE);
            float r = y(0) - y(80);
            mRectf.set(x(-40) - r, y(0) - r+mHeight * Y_PAN, x(-40) + r, y(0) +mHeight * Y_PAN+ r);
            canvas.drawArc(mRectf, 210, 120, false, mPaint);
            mPaint.setStyle(style);

            // degree ticks
            //60
            canvas.rotate(-60, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(85)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //45
            canvas.rotate(15, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(83)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //30
            canvas.rotate(15, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(85)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //20
            canvas.rotate(10, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(83)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //10
            canvas.rotate(10, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(83)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            // center arrow
            canvas.rotate(10, x(-40), y(0)+mHeight * Y_PAN);
            mPath.reset();
            mPath.moveTo(x(-43), y(90)+mHeight * Y_PAN);
            mPath.lineTo(x(-40), y(80)+mHeight * Y_PAN);
            mPath.lineTo(x(-37), y(90)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);

            //10
            canvas.rotate(10, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(83)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //20
            canvas.rotate(10, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(83)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //30
            canvas.rotate(10, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(85)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //45
            canvas.rotate(15, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(83)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            //60
            canvas.rotate(15, x(-40), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(-40), y(85)+mHeight * Y_PAN, x(-40), y(80)+mHeight * Y_PAN, mPaint);

            canvas.rotate(-60, x(-40), y(0)+mHeight * Y_PAN);

            canvas.restore();

            //bank arrow
            mPath.reset();
            mPath.moveTo(x(-37), y(70)+mHeight * Y_PAN);
            mPath.lineTo(x(-40), y(80)+mHeight * Y_PAN);
            mPath.lineTo(x(-43), y(70)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);
            // inclinometer, displace +-20 of screen from +- 10 degrees
            canvas.drawRect(x(-43 + mInclinometer ), y(69)+mHeight * Y_PAN, x(-37 + mInclinometer ), y(69)+mHeight * Y_PAN, mPaint);


            // draw airplane wings
            mPaint.setColor(Color.YELLOW);
            canvas.drawRect(x(-60), y(1)+mHeight * Y_PAN, x(-50), y(-1)+mHeight * Y_PAN, mPaint);
            canvas.drawRect(x(-30), y(1)+mHeight * Y_PAN, x(-20), y(-1)+mHeight * Y_PAN, mPaint);

            // draw airplane triangle
            mPath.reset();
            mPath.moveTo(x(-40), y(0)+mHeight * Y_PAN);
            mPath.lineTo(x(-47), y(-10)+mHeight * Y_PAN);
            mPath.lineTo(x(-40), y(-5)+mHeight * Y_PAN);
            mPath.lineTo(x(-33), y(-10)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);

            /**
             * Speed tape
             */
            mPaint.setColor(Color.WHITE);
            canvas.save();
            canvas.clipRect(x(-95), y(75)+mHeight * Y_PAN, x(-75), y(-75)+mHeight * Y_PAN);
            canvas.translate(0, y(0) - y(mSpeed * 3));

            // lines, just draw + - 30
            float tens = Math.round(mSpeed / 10f) * 10f;
            for (float c = tens - 30; c <= tens + 30; c += 10) {
                if (c < 0) {
                    continue; // no negative speed
                }  // following lines, c*2 is a different scale for landscape mode than portrait which used c * SPEED_TEN
                canvas.drawLine(x(-75), y(c * 3)+mHeight * Y_PAN, x(-80), y(c * 3)+mHeight * Y_PAN, mPaint);
                canvas.drawText("" + Math.round(Math.abs(c)), x(-88), y(c * 3)+mHeight * Y_PAN, mPaint);
            }
            for (float c = tens - 30; c <= tens + 30; c += 5) {
                if (c < 20) {
                    continue; // no slow or negative speed  SR mod
                }
                canvas.drawLine(x(-78), y(c * 3)+mHeight * Y_PAN, x(-75), y(c * 3)+mHeight * Y_PAN, mPaint);
            }
// SR add speed ranges  white arc, green arc, yellow arc, red range, VMC, VYse - canvas is clipped, so draw all speed segments.

            if (mVs1 > 0) {
                mPaint.setColor(Color.GREEN); //VS1
                canvas.drawRect(x(-95), y(mVs1 * 3) + mHeight * Y_PAN, x(-89), y(mVno * 3) + mHeight * Y_PAN, mPaint);
            }
            if (mVs0 > 0) {
                mPaint.setColor(Color.WHITE); //VS0
                canvas.drawRect(x(-95), y(mVs0 * 3) + mHeight * Y_PAN, x(-92), y(mVfe * 3) + mHeight * Y_PAN, mPaint);
            }
            if (mVno > 0) {
                mPaint.setColor(Color.YELLOW); //VNO
                canvas.drawRect(x(-95), y(mVno * 3) + mHeight * Y_PAN, x(-89), y(mVne * 3) + mHeight * Y_PAN, mPaint);
            }
            if (mVne > 0) {
                mPaint.setColor(Color.RED); //VNE
                canvas.drawRect(x(-95), y(mVne * 3) + mHeight * Y_PAN, x(-89), y(400 * 3) + mHeight * Y_PAN, mPaint);
            }
            if (mVmc > 0) {
                mPaint.setColor(Color.RED); //Vmc
                canvas.drawRect(x(-95), y(mVmc * 3) + mHeight * Y_PAN, x(-88), y((mVmc+1) * 3) + mHeight * Y_PAN, mPaint);
            }
            if (mVyse > 0) {
                mPaint.setColor(Color.BLUE); //Vyse
                canvas.drawRect(x(-95), y(mVyse * 3) + mHeight * Y_PAN, x(-88), y((mVyse+1) * 3) + mHeight * Y_PAN, mPaint);
                // SR  C172S speeds in knots indicated  VNE 163 VNO 129 VFE 85  VS1  48  VS0  40
                // for planes with no flaps, no white line, set Vs0 to 0.  Set Vmc & Vyse to 0 to prevent bars from showing.
            }


            canvas.restore();

            // trend
            mPaint.setColor(Color.MAGENTA);
            if (mSpeedChange > 0) {
                canvas.drawRect(x(-77), y(mSpeedChange * 3)+mHeight * Y_PAN, x(-75), y(0)+mHeight * Y_PAN, mPaint);
            } else {
                canvas.drawRect(x(-77), y(0)+mHeight * Y_PAN, x(-75), y(mSpeedChange * 3)+mHeight * Y_PAN, mPaint);
            }

            // value
            mPaint.setColor(Color.BLACK);

            mPath.reset();
            mPath.moveTo(x(-90), y(7)+mHeight * Y_PAN);
            mPath.lineTo(x(-80), y(7)+mHeight * Y_PAN);
            mPath.lineTo(x(-75), y(0)+mHeight * Y_PAN);
            mPath.lineTo(x(-80), y(-6)+mHeight * Y_PAN);
            mPath.lineTo(x(-90), y(-6)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);

            mPaint.setColor(Color.WHITE);
            canvas.drawText("" + Math.round(Math.abs(mSpeed)), x(-88), y(-2)+mHeight * Y_PAN, mPaint);

            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(-95), y(75)+mHeight * Y_PAN, x(-75), y(-75)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);

            /**
             * Altitude tape
             */
            mPaint.setColor(Color.WHITE);
            canvas.save();
            canvas.clipRect(x(-5), y(75)+mHeight * Y_PAN, x(15), y(-75)+mHeight * Y_PAN);
            canvas.translate(0, y(0) - y(mAltitude * 3 / 10f)); // alt is dealt in 10's of feet
            // SR use different scaling for moving altitude portrait mode uses ALTITUDE_THOUSAND
            // lines, just draw + and - 300 ft.
            float hundreds = Math.round(mAltitude / 100f) * 100f;
            for (float c = (hundreds - 300) / 10f; c <= (hundreds + 300) / 10f; c += 10) {
                canvas.drawLine(x(-5), y(c * 3)+mHeight * Y_PAN, x(0), y(c * 3)+mHeight * Y_PAN, mPaint);
                canvas.drawText(Math.round(c) + "0", x(0), y(c * 3)+mHeight * Y_PAN, mPaint);
            }
            for (float c = (hundreds - 300) / 10f; c <= (hundreds + 300) / 10f; c += 2) {
                canvas.drawLine(x(-5), y(c * 3)+mHeight * Y_PAN, x(-2), y(c * 3)+mHeight * Y_PAN, mPaint);
            }
            canvas.restore();

            // trend
            mPaint.setColor(Color.MAGENTA);
            if (mAltitudeChange > 0) {
                canvas.drawRect(x(-5), y(mAltitudeChange * 3 / 10f)+mHeight * Y_PAN, x(-3), y(0)+mHeight * Y_PAN, mPaint);
            } else {
                canvas.drawRect(x(-5), y(0)+mHeight * Y_PAN, x(-3), y(mAltitudeChange * 3 / 10f)+mHeight * Y_PAN, mPaint);
            }

            // value
            mPaint.setColor(Color.BLACK);

            mPath.reset();
            mPath.moveTo(x(-5), y(0)+mHeight * Y_PAN);
            mPath.lineTo(x(0), y(7)+mHeight * Y_PAN);
            mPath.lineTo(x(15), y(7)+mHeight * Y_PAN);
            mPath.lineTo(x(15), y(-6)+mHeight * Y_PAN);
            mPath.lineTo(x(0), y(-6)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);

            mPaint.setColor(Color.WHITE);
            canvas.drawText(Math.round(mAltitude) + "", x(0), y(-2)+mHeight * Y_PAN, mPaint);

            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(-5), y(75)+mHeight * Y_PAN, x(15), y(-75)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);


            /**
             * VSI tape
             * scaling changed to 2x from VSI_FIVE used for portrait mode
             */


            mPaint.setColor(Color.WHITE);

            //lines
            canvas.drawLine(x(17), y(5 * 3)+mHeight * Y_PAN, x(15), y(5 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawLine(x(18), y(10 * 3)+mHeight * Y_PAN, x(15), y(10 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawLine(x(17), y(15 * 3)+mHeight * Y_PAN, x(15), y(15 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawLine(x(17), y(-5 * 3)+mHeight * Y_PAN, x(15), y(-5 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawLine(x(18), y(-10 * 3)+mHeight * Y_PAN, x(15), y(-10 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawLine(x(17), y(-15 * 3)+mHeight * Y_PAN, x(15), y(-15 * 3)+mHeight * Y_PAN, mPaint);


            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            mPath.reset();
            mPath.moveTo(x(15), y(20 * 3)+mHeight * Y_PAN);
            mPath.lineTo(x(20), y(20 * 3)+mHeight * Y_PAN);
            mPath.lineTo(x(20), y(2.5f * 3)+mHeight * Y_PAN);
            mPath.lineTo(x(15), y(0 * 3)+mHeight * Y_PAN);
            mPath.lineTo(x(20), y(-2.5f * 3)+mHeight * Y_PAN);
            mPath.lineTo(x(20), y(-20 * 3)+mHeight * Y_PAN);
            mPath.lineTo(x(15), y(-20 * 3)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);
            mPaint.setStyle(style);


            // text on VSI
            canvas.drawText("1", x(17), y(11 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawText("2", x(17), y(21 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawText("1", x(17), y(-9 * 3)+mHeight * Y_PAN, mPaint);
            canvas.drawText("2", x(17), y(-19 * 3)+mHeight * Y_PAN, mPaint);


            // value
            mPaint.setColor(Color.BLACK);

            float offs = mVsi / 100f * 2;
            mPath.reset();
            mPath.moveTo(x(15), y(0 * 3 + offs)+mHeight * Y_PAN);
            mPath.lineTo(x(20), y(2.5f * 3 + offs)+mHeight * Y_PAN);
            mPath.lineTo(x(25), y(2.5f * 3 + offs)+mHeight * Y_PAN);
            mPath.lineTo(x(25), y(-2.5f * 3 + offs)+mHeight * Y_PAN);
            mPath.lineTo(x(20), y(-2.5f * 3 + offs)+mHeight * Y_PAN);
            mPath.lineTo(x(15), y(0 * 3 + offs)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawPath(mPath, mPaint);
            mPaint.setStyle(style);

            // VSI hundreds
            //int hvsi = (int) ((Math.abs(mVsi) % 1000f) / 100f);  // modulo function is not appropriate - only keeps the hundreds of f/m. Need 1000's place too!
            int hvsi = (int) (Math.round(mVsi  / 100f));
            canvas.drawText(hvsi + "", x(19), y(0 * 3 + offs)+mHeight * Y_PAN - (mPaint.descent() + mPaint.ascent()) / 2,
                    mPaint);


            /**
             * Compass
             */

            // arrow
            mPaint.setColor(Color.WHITE);
            mPath.reset();
            mPath.moveTo(x(57), y(70)+mHeight * Y_PAN);
            mPath.lineTo(x(60), y(60)+mHeight * Y_PAN);
            mPath.lineTo(x(63), y(70)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);

            canvas.save();

            // half standrad rate, 9 degrees in 6 seconds
            canvas.rotate(-18, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(65)+mHeight * Y_PAN, mPaint);

            // standrad rate, 18 degrees in 6 seconds
            canvas.rotate(9, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(65)+mHeight * Y_PAN, mPaint);

            // standrad rate, 18 degrees in 6 seconds
            canvas.rotate(18, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(65)+mHeight * Y_PAN, mPaint);

            // half standrad rate, 9 degrees in 6 seconds
            canvas.rotate(9, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(65)+mHeight * Y_PAN, mPaint);

            canvas.restore();

            //draw 12, 30 degree marks.
            canvas.save();

            canvas.rotate(-mYaw, x(60), y(0)+mHeight * Y_PAN);

            offset = (mPaint.descent() + mPaint.ascent()) / 2;

            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("N", x(60) + offset, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("3", x(60) + offset, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("6", x(60) + offset, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("E", x(60) + offset, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("12", x(60) + offset * 2, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("15", x(60) + offset * 2, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("S", x(60) + offset, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("21", x(60) + offset * 2, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("24", x(60) + offset * 2, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("W", x(60) + offset, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("30", x(60) + offset * 2, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(53)+mHeight * Y_PAN, mPaint);
            canvas.drawText("33", x(60) + offset * 2, y(45)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);
            canvas.rotate(10, x(60), y(0)+mHeight * Y_PAN);
            canvas.drawLine(x(60), y(60)+mHeight * Y_PAN, x(60), y(55)+mHeight * Y_PAN, mPaint);


            canvas.restore();

            // airplane
            mPaint.setColor(Color.WHITE);
            canvas.drawLine(x(60), y(-20)+mHeight * Y_PAN, x(60), y(20)+mHeight * Y_PAN, mPaint);

            //draw heading
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(55), y(68)+mHeight * Y_PAN, x(65), y(80)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(55), y(68)+mHeight * Y_PAN, x(65), y(80)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);
            canvas.drawText(Math.round((mYaw + 360) % 360) + "\u00B0", x(56), y(70)+mHeight * Y_PAN, mPaint);




            // draw rate of turn arc.
            // try without mPaint.setStrokeWidth(4 * mDpi);
            mPaint.setColor(Color.MAGENTA);
            mPaint.setStyle(Paint.Style.STROKE);
            r = y(0) - y(60);
            mRectf.set(x(60) - r, y(0) - r+mHeight * Y_PAN, x(60) + r, y(0) + r+mHeight * Y_PAN);
            canvas.drawArc(mRectf, -90, mTurnTrend, false, mPaint);
            mPaint.setStyle(style);

            // CDI

            canvas.save();
            canvas.rotate((mTo - mYaw + 360) % 360, x(60), y(0)+mHeight * Y_PAN);
            //draw dots for displacement.  adjusted scale for landscape
            mPaint.setColor(Color.WHITE);

            for (float i = 0; i < 20; i += 4) {
                canvas.drawCircle(x(56 - i), y(0)+mHeight * Y_PAN, y(0) - y(1), mPaint);
                canvas.drawCircle(x(64 + i), y(0)+mHeight * Y_PAN, y(0) - y(1), mPaint);
            }
            mPaint.setColor(Color.MAGENTA);
            canvas.drawLine(x(60), y(-25)+mHeight * Y_PAN, x(60), y(-42)+mHeight * Y_PAN, mPaint); // three to break up CDI
            canvas.drawLine(x(60), y(25)+mHeight * Y_PAN, x(60), y(42)+mHeight * Y_PAN, mPaint);
            mPath.reset();
            mPath.moveTo(x(60), y(45)+mHeight * Y_PAN);
            mPath.lineTo(x(58), y(40)+mHeight * Y_PAN);
            mPath.lineTo(x(62), y(40)+mHeight * Y_PAN);
            canvas.drawPath(mPath, mPaint);
            mPaint.setStrokeWidth(2 * mDpi);
            canvas.drawLine(x(mCdi * 4+60), y(-30)+mHeight * Y_PAN, x(mCdi * 4+60), y(30)+mHeight * Y_PAN, mPaint);
            canvas.restore();


            //draw course
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(85), y(35)+mHeight * Y_PAN, x(95), y(23)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(85), y(35)+mHeight * Y_PAN, x(95), y(23)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);
            canvas.drawText(Math.round((mTo + 360) % 360) + "\u00B0", x(86), y(25)+mHeight * Y_PAN, mPaint);

            //draw waypoint
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(80), y(-55)+mHeight * Y_PAN, x(95), y(-67)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(80), y(-55)+mHeight * Y_PAN, x(95), y(-67)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);
            canvas.drawText("next"  , x(68), y(-64)+mHeight * Y_PAN, mPaint);
            // State-aware display logic for waypoint ID
            if (!mGpsInitialized) {
                // GPS hasn't initialized yet
                mPaint.setColor(Color.YELLOW);
                canvas.drawText("GPS", x(81), y(-64)+mHeight * Y_PAN, mPaint);
                mPaint.setColor(Color.WHITE);
            } else if (mIDnext == null || mIDnext.isEmpty()) {
                // GPS initialized but no flight plan
                canvas.drawText(" ---", x(81), y(-64)+mHeight * Y_PAN, mPaint);
            } else {
                // Valid waypoint
                canvas.drawText(mIDnext, x(81), y(-64)+mHeight * Y_PAN, mPaint);
            }


            //canvas.drawText(mIDnext  , x(81), y(-64)+mHeight * Y_PAN, mPaint);

            //draw dist to wpt
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(80), y(-67)+mHeight * Y_PAN, x(95), y(-79)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(80), y(-67)+mHeight * Y_PAN, x(95), y(-79)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);
            canvas.drawText("dist", x(68), y(-76)+mHeight * Y_PAN, mPaint);
            // State-aware display logic for distance
            if (!mGpsInitialized) {
                mPaint.setColor(Color.YELLOW);
                canvas.drawText("INIT", x(81), y(-76)+mHeight * Y_PAN, mPaint);
                mPaint.setColor(Color.WHITE);
            } else if (mDistnext == 0.0 && (mIDnext == null || mIDnext.isEmpty())) {
                // GPS initialized but no flight plan
                canvas.drawText(" ---", x(81), y(-76)+mHeight * Y_PAN, mPaint);
            } else {
                canvas.drawText(Math.round(mDistnext*10.0)/10.0+"" , x(81), y(-76)+mHeight * Y_PAN, mPaint);
            }

            //draw time to wpt
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(80), y(-79)+mHeight * Y_PAN, x(95), y(-91)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(80), y(-79)+mHeight * Y_PAN, x(95), y(-91)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);
            canvas.drawText(" ete", x(68), y(-88)+mHeight * Y_PAN, mPaint);
            // State-aware display logic for ETE
            if (!mGpsInitialized) {
                mPaint.setColor(Color.YELLOW);
                canvas.drawText("....", x(81), y(-88)+mHeight * Y_PAN, mPaint);
                mPaint.setColor(Color.WHITE);
            } else if (mTimenext == null || mTimenext.equals("--:--")) {
                // GPS initialized but no flight plan or no valid ETE
                canvas.drawText(" ---", x(81), y(-88)+mHeight * Y_PAN, mPaint);
            } else {
                canvas.drawText(mTimenext, x(81), y(-88)+mHeight * Y_PAN, mPaint);
            }

            // Warning.  Removing for landscape
            //mPaint.setColor(Color.YELLOW);
            //canvas.drawText(mContext.getString(R.string.SeeHelp), x(-95), y(-45), mPaint);

            /*
             * draw VDI
             */
            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(-8), y(50)+mHeight * Y_PAN, x(-5), y(-50)+mHeight * Y_PAN, mPaint);
            canvas.drawLine(x(-8), y(0)+mHeight * Y_PAN, x(-5), y(0)+mHeight * Y_PAN, mPaint);
            mPaint.setStyle(style);

            //draw bars in 10s  rescaled for landscape
            canvas.drawCircle(x(-6), y((float) VNAV.BAR_DEGREES * 8 * VDI_DEGREE)+mHeight * Y_PAN, y(0) - y(1), mPaint);
            canvas.drawCircle(x(-6), y((float) VNAV.BAR_DEGREES * 4 * VDI_DEGREE)+mHeight * Y_PAN, y(0) - y(1), mPaint);
            canvas.drawCircle(x(-6), y(-(float) VNAV.BAR_DEGREES * 4 * VDI_DEGREE)+mHeight * Y_PAN, y(0) - y(1), mPaint);
            canvas.drawCircle(x(-6), y(-(float) VNAV.BAR_DEGREES * 8 * VDI_DEGREE)+mHeight * Y_PAN, y(0) - y(1), mPaint);

            // reminder from instruments/vnav.java
            //  public static final double BAR_DEGREES = 0.14f;
            //	public static final double APPROACH_DISTANCE = 15;
            // private static final float VDI_DEGREE = 30f;
            //public static final double HI = 3.7;
            //public static final double LOW = 2.3;

            //draw VDI circle
            if (mVdi >= VNAV.HI) {
                mPaint.setColor(Color.MAGENTA);
            } else if (mVdi <= VNAV.LOW) {
                mPaint.setColor(Color.MAGENTA);
            } else {
                mPaint.setColor(Color.CYAN);
            }
            float val = 3f - mVdi;
            canvas.drawCircle(x(-6), y(val * VDI_DEGREE /1.5f )+mHeight * Y_PAN, y(0) - y(2), mPaint);
            mPaint.setColor(Color.WHITE);

            canvas.drawText("G", x(-8), y(51)+mHeight * Y_PAN, mPaint);
            return;

        } else {

            /*
             * draw pitch / roll
             */
            canvas.save();


            Paint.Style style = mPaint.getStyle();

            canvas.rotate(mRoll, x(0), y(0));
            canvas.translate(0, y(0) - y(mPitch * PITCH_DEGREE));

            mPaint.setColor(Color.BLUE);
            canvas.drawRect(x(-400), y(PITCH_DEGREE * 90), x(400), y(0), mPaint);

            mPaint.setColor(0xFF826644);
            canvas.drawRect(x(-400), y(0), x(400), y(-PITCH_DEGREE * 90), mPaint);


            //center attitude degrees
            mPaint.setColor(Color.WHITE);
            canvas.drawLine(x(-150), y(0), x(150), y(0), mPaint);

            // degree lines
            float degrees = ((float) Math.round((mPitch + 1.25) / 2.5f) * 2.5f);
            float offset = (mPaint.descent() + mPaint.ascent()) / 2;

            for (float d = -12.5f; d <= 12.5f; d += 2.5) {
                float inc = degrees + d;
                if (0 == inc % 10f) {
                    canvas.drawLine(x(-12), y(inc * PITCH_DEGREE), x(12), y(inc * PITCH_DEGREE), mPaint);
                    if (0 == inc) {
                        continue;
                    }
                    canvas.drawText(" " + Math.round(Math.abs(inc)), x(12), y(inc * PITCH_DEGREE) - offset, mPaint);
                }
                if (0 == inc % 5f) {
                    canvas.drawLine(x(-4), y(inc * PITCH_DEGREE), x(4), y(inc * PITCH_DEGREE), mPaint);
                } else {
                    canvas.drawLine(x(-2), y(inc * PITCH_DEGREE), x(2), y(inc * PITCH_DEGREE), mPaint);
                }
            }


            canvas.restore();


        /*
         * draw AOA


         */

        canvas.save();

        int c1, c2, c3, c4, c5, c6, c7, c8, c9;

        c1 = Color.GRAY;
        c2 = Color.GRAY;
        c3 = Color.GRAY;
        c4 = Color.GRAY;
        c5 = Color.GRAY;
        c6 = Color.GRAY;
        c7 = Color.GRAY;
        c8 = Color.GRAY;
        c9 = Color.GRAY;

        if(mAoa > (1f - 1f/6f)) {
            c9 = Color.RED;
        }
        if(mAoa > (1f - 2f/6f)) {
            c8 = Color.RED;
        }
        if (mAoa > (1f - 2.5f/6f)) {
            c7 = Color.YELLOW;
        }
        if (mAoa > (1f - 3f/6f)) {
            c6 = Color.YELLOW;
        }
        if (mAoa > (1f - 3.5f/6f)) {
            c5 = Color.YELLOW;
        }
        if (mAoa > (1f - 4f/6f)) {
            c4 = Color.YELLOW;
        }
        if (mAoa > (1f - 4.5f/6f)) {
            c3 = Color.GREEN;
        }
        if (mAoa > (1f - 5.0f/6f)) {
            c2 = Color.GREEN;
        }
        if (mAoa >= (0)) {
            c1 = Color.GREEN;
        }

        mPaint.setColor(Color.BLACK);
        mPath.reset();
        mPath.moveTo(x(-45) , y(31));
        mPath.lineTo(x(-45), y(5));
        mPath.lineTo(x(-25), y(5));
        mPath.lineTo(x(-25), y(31));

        canvas.drawPath(mPath, mPaint);

        mPaint.setColor(c1);
        canvas.drawLine(x(-44), y(6), x(-26), y(6), mPaint);

        mPaint.setColor(c2);
        canvas.drawLine(x(-44), y(9), x(-26), y(9), mPaint);

        mPaint.setColor(c3);
        canvas.drawLine(x(-44), y(12), x(-38), y(12), mPaint);
        canvas.drawLine(x(-32), y(12), x(-26), y(12), mPaint);
        canvas.drawCircle(x(-35), y(12), 4, mPaint);

        mPaint.setColor(c4);
        canvas.drawLine(x(-44), y(15), x(-26), y(15), mPaint);

        mPaint.setColor(c5);
        canvas.drawLine(x(-44), y(18), x(-38), y(18), mPaint);
        canvas.drawLine(x(-32), y(18), x(-26), y(18), mPaint);

        //chevrons
        mPaint.setColor(c6);
        canvas.drawLine(x(-44), y(21), x(-35), y(18), mPaint);
        canvas.drawLine(x(-35), y(18), x(-26), y(21), mPaint);

        mPaint.setColor(c7);
        canvas.drawLine(x(-44), y(24), x(-35), y(21), mPaint);
        canvas.drawLine(x(-35), y(21), x(-26), y(24), mPaint);

        mPaint.setColor(c8);
        canvas.drawLine(x(-44), y(27), x(-35), y(24), mPaint);
        canvas.drawLine(x(-35), y(24), x(-26), y(27), mPaint);

        mPaint.setColor(c9);
        canvas.drawLine(x(-44), y(30), x(-35), y(27), mPaint);
        canvas.drawLine(x(-35), y(27), x(-26), y(30), mPaint);

        canvas.restore();


            canvas.save();

            canvas.rotate(mRoll, x(0), y(0));

            //draw roll arc
            mPaint.setColor(Color.WHITE);
            mPaint.setStyle(Paint.Style.STROKE);
            float r = y(0) - y(70);
            mRectf.set(x(0) - r, y(0) - r, x(0) + r, y(0) + r);
            canvas.drawArc(mRectf, 210, 120, false, mPaint);
            mPaint.setStyle(style);

            // degree ticks
            //60
            canvas.rotate(-60, x(0), y(0));
            canvas.drawLine(x(0), y(75), x(0), y(70), mPaint);

            //45
            canvas.rotate(15, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            //30
            canvas.rotate(15, x(0), y(0));
            canvas.drawLine(x(0), y(75), x(0), y(70), mPaint);

            //20
            canvas.rotate(10, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            //10
            canvas.rotate(10, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            // center arrow
            canvas.rotate(10, x(0), y(0));
            mPath.reset();
            mPath.moveTo(x(-7), y(75));
            mPath.lineTo(x(0), y(70));
            mPath.lineTo(x(7), y(75));
            canvas.drawPath(mPath, mPaint);

            //10
            canvas.rotate(10, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            //20
            canvas.rotate(10, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            //30
            canvas.rotate(10, x(0), y(0));
            canvas.drawLine(x(0), y(75), x(0), y(70), mPaint);

            //45
            canvas.rotate(15, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            //60
            canvas.rotate(15, x(0), y(0));
            canvas.drawLine(x(0), y(73), x(0), y(70), mPaint);

            canvas.rotate(-60, x(0), y(0));

            canvas.restore();

            //bank arrow
            mPath.reset();
            mPath.moveTo(x(7), y(65));
            mPath.lineTo(x(0), y(70));
            mPath.lineTo(x(-7), y(65));
            canvas.drawPath(mPath, mPaint);
            // inclinometer, displace +-20 of screen from +- 10 degrees
            canvas.drawRect(x(-7 + mInclinometer * 2), y(64), x(7 + mInclinometer * 2), y(62), mPaint);


            // draw airplane wings
            mPaint.setColor(Color.YELLOW);
            canvas.drawRect(x(-45), y(1), x(-20), y(-1), mPaint);
            canvas.drawRect(x(20), y(1), x(45), y(-1), mPaint);

            // draw airplane triangle
            mPath.reset();
            mPath.moveTo(x(0), y(0));
            mPath.lineTo(x(-15), y(-10));
            mPath.lineTo(x(0), y(-5));
            mPath.lineTo(x(15), y(-10));
            canvas.drawPath(mPath, mPaint);

            /**
             * Speed tape
             */
            mPaint.setColor(Color.WHITE);
            canvas.save();
            canvas.clipRect(x(-80), y(35), x(-50), y(-35));
            canvas.translate(0, y(0) - y(mSpeed * SPEED_TEN));

            // lines, just draw + - 30
            float tens = Math.round(mSpeed / 10f) * 10f;
            for (float c = tens - 30; c <= tens + 30; c += 10) {
                if (c < 0) {
                    continue; // no negative speed
                }
                canvas.drawLine(x(-50), y(c * SPEED_TEN), x(-55), y(c * SPEED_TEN), mPaint);
                canvas.drawText("" + Math.round(Math.abs(c)), x(-75), y(c * SPEED_TEN), mPaint);
            }
            for (float c = tens - 30; c <= tens + 30; c += 5) {
                if (c < 0) {
                    continue; // no negative speed
                }
                canvas.drawLine(x(-50), y(c * SPEED_TEN), x(-53), y(c * SPEED_TEN), mPaint);
            }

            canvas.restore();

            // trend
            mPaint.setColor(Color.MAGENTA);
            if (mSpeedChange > 0) {
                canvas.drawRect(x(-53), y(mSpeedChange * SPEED_TEN), x(-50), y(0), mPaint);
            } else {
                canvas.drawRect(x(-53), y(0), x(-50), y(mSpeedChange * SPEED_TEN), mPaint);
            }

            // value
            mPaint.setColor(Color.BLACK);

            mPath.reset();
            mPath.moveTo(x(-80), y(3));
            mPath.lineTo(x(-55), y(3));
            mPath.lineTo(x(-50), y(0));
            mPath.lineTo(x(-55), y(-3));
            mPath.lineTo(x(-80), y(-3));
            canvas.drawPath(mPath, mPaint);

            mPaint.setColor(Color.WHITE);
            canvas.drawText("" + Math.round(Math.abs(mSpeed)), x(-75), y(-2), mPaint);

            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(-80), y(35), x(-50), y(-35), mPaint);
            mPaint.setStyle(style);

            /**
             * Altitude tape
             */
            mPaint.setColor(Color.WHITE);
            canvas.save();
            canvas.clipRect(x(35), y(35), x(85), y(-35));
            canvas.translate(0, y(0) - y(mAltitude * ALTITUDE_THOUSAND / 10f)); // alt is dealt in 10's of feet

            // lines, just draw + and - 300 ft.
            float hundreds = Math.round(mAltitude / 100f) * 100f;
            for (float c = (hundreds - 300) / 10f; c <= (hundreds + 300) / 10f; c += 10) {
                canvas.drawLine(x(50), y(c * ALTITUDE_THOUSAND), x(55), y(c * ALTITUDE_THOUSAND), mPaint);
                canvas.drawText(Math.round(c) + "0", x(55), y(c * ALTITUDE_THOUSAND), mPaint);
            }
            for (float c = (hundreds - 300) / 10f; c <= (hundreds + 300) / 10f; c += 2) {
                canvas.drawLine(x(50), y(c * ALTITUDE_THOUSAND), x(53), y(c * ALTITUDE_THOUSAND), mPaint);
            }
            canvas.restore();

            // trend
            mPaint.setColor(Color.MAGENTA);
            if (mAltitudeChange > 0) {
                canvas.drawRect(x(50), y(mAltitudeChange * ALTITUDE_THOUSAND / 10f), x(52), y(0), mPaint);
            } else {
                canvas.drawRect(x(50), y(0), x(52), y(mAltitudeChange * ALTITUDE_THOUSAND / 10f), mPaint);
            }

            // value
            mPaint.setColor(Color.BLACK);

            mPath.reset();
            mPath.moveTo(x(50), y(0));
            mPath.lineTo(x(55), y(3));
            mPath.lineTo(x(85), y(3));
            mPath.lineTo(x(85), y(-3));
            mPath.lineTo(x(55), y(-3));
            canvas.drawPath(mPath, mPaint);

            mPaint.setColor(Color.WHITE);
            canvas.drawText(Math.round(mAltitude) + "", x(55), y(-2), mPaint);

            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(50), y(35), x(85), y(-35), mPaint);
            mPaint.setStyle(style);


            /**
             * VSI tape
             */


            mPaint.setColor(Color.WHITE);

            //lines
            canvas.drawLine(x(90), y(5 * VSI_FIVE), x(85), y(5 * VSI_FIVE), mPaint);
            canvas.drawLine(x(95), y(10 * VSI_FIVE), x(85), y(10 * VSI_FIVE), mPaint);
            canvas.drawLine(x(90), y(15 * VSI_FIVE), x(85), y(15 * VSI_FIVE), mPaint);
            canvas.drawLine(x(90), y(-5 * VSI_FIVE), x(85), y(-5 * VSI_FIVE), mPaint);
            canvas.drawLine(x(95), y(-10 * VSI_FIVE), x(85), y(-10 * VSI_FIVE), mPaint);
            canvas.drawLine(x(90), y(-15 * VSI_FIVE), x(85), y(-15 * VSI_FIVE), mPaint);


            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            mPath.reset();
            mPath.moveTo(x(85), y(20 * VSI_FIVE));
            mPath.lineTo(x(98), y(20 * VSI_FIVE));
            mPath.lineTo(x(98), y(5 * VSI_FIVE));
            mPath.lineTo(x(85), y(0 * VSI_FIVE));
            mPath.lineTo(x(98), y(-5 * VSI_FIVE));
            mPath.lineTo(x(98), y(-20 * VSI_FIVE));
            mPath.lineTo(x(85), y(-20 * VSI_FIVE));
            canvas.drawPath(mPath, mPaint);
            mPaint.setStyle(style);


            // text on VSI
            canvas.drawText("1", x(90), y(11 * VSI_FIVE), mPaint);
            canvas.drawText("2", x(90), y(21 * VSI_FIVE), mPaint);
            canvas.drawText("1", x(90), y(-9 * VSI_FIVE), mPaint);
            canvas.drawText("2", x(90), y(-19 * VSI_FIVE), mPaint);


            // value
            mPaint.setColor(Color.BLACK);

            float offs = mVsi / 100f * VSI_FIVE;
            mPath.reset();
            mPath.moveTo(x(85), y(0 * VSI_FIVE + offs));
            mPath.lineTo(x(92), y(2.5f * VSI_FIVE + offs));
            mPath.lineTo(x(98), y(2.5f * VSI_FIVE + offs));
            mPath.lineTo(x(98), y(-2.5f * VSI_FIVE + offs));
            mPath.lineTo(x(92), y(-2.5f * VSI_FIVE + offs));
            mPath.lineTo(x(85), y(0 * VSI_FIVE + offs));
            canvas.drawPath(mPath, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawPath(mPath, mPaint);
            mPaint.setStyle(style);

            // VSI hundreds
            int hvsi = (int) ((Math.abs(mVsi) % 1000f) / 100f);
            canvas.drawText(hvsi + "", x(90), y(0 * VSI_FIVE + offs) - (mPaint.descent() + mPaint.ascent()) / 2,
                    mPaint);


            /**
             * Compass
             */

            // arrow
            mPaint.setColor(Color.WHITE);
            mPath.reset();
            mPath.moveTo(x(-5), y(-60));
            mPath.lineTo(x(0), y(-65));
            mPath.lineTo(x(5), y(-60));
            canvas.drawPath(mPath, mPaint);

            canvas.save();

            // half standrad rate, 9 degrees in 6 seconds
            canvas.rotate(-18, x(0), y(-95));
            canvas.drawLine(x(0), y(-60), x(0), y(-65), mPaint);

            // standrad rate, 18 degrees in 6 seconds
            canvas.rotate(9, x(0), y(-95));
            canvas.drawLine(x(0), y(-60), x(0), y(-65), mPaint);

            // standrad rate, 18 degrees in 6 seconds
            canvas.rotate(18, x(0), y(-95));
            canvas.drawLine(x(0), y(-60), x(0), y(-65), mPaint);

            // half standrad rate, 9 degrees in 6 seconds
            canvas.rotate(9, x(0), y(-95));
            canvas.drawLine(x(0), y(-60), x(0), y(-65), mPaint);

            canvas.restore();

            //draw 12, 30 degree marks.
            canvas.save();

            canvas.rotate(-mYaw, x(0), y(-95));

            offset = (mPaint.descent() + mPaint.ascent()) / 2;

            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("N", x(0) + offset, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("3", x(0) + offset, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("6", x(0) + offset, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("E", x(0) + offset, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("12", x(0) + offset * 2, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("15", x(0) + offset * 2, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("S", x(0) + offset, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("21", x(0) + offset * 2, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("24", x(0) + offset * 2, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("W", x(0) + offset, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("30", x(0) + offset * 2, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));
            canvas.drawLine(x(0), y(-65), x(0), y(-70), mPaint);
            canvas.drawText("33", x(0) + offset * 2, y(-75), mPaint);
            canvas.rotate(30, x(0), y(-95));

            canvas.restore();

            // airplane
            mPaint.setColor(Color.WHITE);
            canvas.drawLine(x(0), y(-105), x(0), y(-85), mPaint);

            //draw heading
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(-13), y(-50), x(13), y(-58), mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(-13), y(-50), x(13), y(-58), mPaint);
            mPaint.setStyle(style);
            canvas.drawText(Math.round((mYaw + 360) % 360) + "\u00B0", x(-10), y(-56), mPaint);


            // draw rate of turn arc.
            mPaint.setStrokeWidth(4 * mDpi);
            mPaint.setColor(Color.MAGENTA);
            mPaint.setStyle(Paint.Style.STROKE);
            r = y(-95) - y(-65);
            mRectf.set(x(0) - r, y(-95) - r, x(0) + r, y(-95) + r);
            canvas.drawArc(mRectf, -90, mTurnTrend, false, mPaint);
            mPaint.setStyle(style);

            // CDI

            canvas.save();
            canvas.rotate((mTo - mYaw + 360) % 360, x(0), y(-95));
            //draw dots for displacement.
            mPaint.setColor(Color.WHITE);

            for (float i = 0; i < 25; i += 5) {
                canvas.drawCircle(x(-5 - i), y(-95), y(0) - y(1), mPaint);
                canvas.drawCircle(x(5 + i), y(-95), y(0) - y(1), mPaint);
            }
            mPaint.setColor(Color.MAGENTA);
            canvas.drawLine(x(0), y(-115), x(0), y(-105), mPaint); // three to break up CDI
            canvas.drawLine(x(0), y(-85), x(0), y(-80), mPaint);
            mPath.reset();
            mPath.moveTo(x(0), y(-75));
            mPath.lineTo(x(-5), y(-80));
            mPath.lineTo(x(5), y(-80));
            canvas.drawPath(mPath, mPaint);
            mPaint.setStrokeWidth(2 * mDpi);
            canvas.drawLine(x(mCdi * 5), y(-105), x(mCdi * 5), y(-85), mPaint);
            canvas.restore();


            //draw course
            mPaint.setColor(Color.BLACK);
            canvas.drawRect(x(45), y(-70), x(71), y(-78), mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(45), y(-70), x(71), y(-78), mPaint);
            mPaint.setStyle(style);
            canvas.drawText(Math.round((mTo + 360) % 360) + "\u00B0", x(48), y(-76), mPaint);

            // Warning.
            mPaint.setColor(Color.YELLOW);
            canvas.drawText(mContext.getString(R.string.SeeHelp), x(-95), y(-45), mPaint);

            /*
             * draw VDI
             */
            // boundary
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(Color.WHITE);
            canvas.drawRect(x(45), y(25), x(50), y(-25), mPaint);
            canvas.drawLine(x(45), y(0), x(50), y(0), mPaint);
            mPaint.setStyle(style);

            //draw bars in 10s
            canvas.drawCircle(x(47.5f), y((float) VNAV.BAR_DEGREES * 4 * VDI_DEGREE), y(0) - y(1), mPaint);
            canvas.drawCircle(x(47.5f), y((float) VNAV.BAR_DEGREES * 2 * VDI_DEGREE), y(0) - y(1), mPaint);
            canvas.drawCircle(x(47.5f), y(-(float) VNAV.BAR_DEGREES * 2 * VDI_DEGREE), y(0) - y(1), mPaint);
            canvas.drawCircle(x(47.5f), y(-(float) VNAV.BAR_DEGREES * 4 * VDI_DEGREE), y(0) - y(1), mPaint);

            //draw VDI circle
            if (mVdi >= VNAV.HI) {
                mPaint.setColor(Color.MAGENTA);
            } else if (mVdi <= VNAV.LOW) {
                mPaint.setColor(Color.MAGENTA);
            } else {
                mPaint.setColor(Color.CYAN);
            }
            float val = 3f - mVdi;
            canvas.drawCircle(x(47.5f), y(val * VDI_DEGREE), y(0) - y(1), mPaint);
            mPaint.setColor(Color.WHITE);

            canvas.drawText("G", x(45), y(26), mPaint);

        }
    }

    public void setPitch(float pitch) {
        mPitch = pitch;
    }

    public void setRoll(float roll) {
        mRoll = roll;
    }

    public void setYaw(float yaw) {
        mYaw = yaw;
    }

    public void setSlip(float slip) {
        // limit angle +-10 degrees, judging from actual instrument circle
        if(slip > 10) {
            slip = 10;
        }
        if(slip < -10) {
            slip = -10;
        }

        mInclinometer = (float)slip;
    }

    public void setYawRate(float trend) {
        mTurnTrend = trend * 6; // degree per second
    }

    public void setAoa(float aoa) {
        mAoa = aoa;
    }

    public void setAcceleration(float acceleration) {
    }

    public void setSpeedTrend(float trend) {
        mSpeedChange = trend;
        if(mSpeedChange > 20) {
            mSpeedChange = 20;
        }
        if(mSpeedChange < -20) {
            mSpeedChange = -20;
        }
    }

    public void setAltitudeChange(float ac) {
        mAltitudeChange = ac;
        if(mAltitudeChange > 200) {
            mAltitudeChange = 200;
        }
        if(mAltitudeChange < -200) {
            mAltitudeChange = -200;
        }
    }

    public void setParams(GpsParams params, double bearing, double cdi, double vdi, double distance, String facility, String ete) {

        // Mark GPS as initialized when we receive valid data
        mGpsInitialized = true;

        mTo = (float)(bearing + params.getDeclinition() + 360) % 360f;
        mIDnext = facility;
        mTimenext = ete;
        mDistnext = distance;


                mCdi = (float)cdi; // CDI is in miles, each tick is 1 miles enroute
        if(mCdi > 5) {
            mCdi = 5;
        }
        if(mCdi < -5) {
            mCdi = -5;
        }

        // degrees
        mVdi = (float)vdi;
        if(mVdi > 3.8f) {
            mVdi = 3.8f;
        }
        if(mVdi < 2.2f) {
            mVdi = 2.2f;
        }
    }

    public void setAltitude(float altitude) {
        mAltitude = altitude;
        if(mAltitude > 50000) {
            mAltitude = 50000;
        }
        if(mAltitude < -9000) {
            mAltitude = -9000;
        }

    }

    public void setAirspeed(float airspeed) {
        mSpeed = airspeed;
        if(mSpeed > 500) {
            mSpeed = 500;
        }
    }

    public void setVsi(float vsi) {
        mVsi = vsi;
        if(mVsi > 2000) {
            mVsi = 2000;
        }
        if(mVsi < -2000) {
            mVsi = -2000;
        }

    }
}
